package com.pam.recap.ui.feature.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.money.PercentChange
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.time.ClockProvider
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.core.time.RetentionWindow
import com.pam.recap.core.time.SystemClockProvider
import com.pam.recap.data.widget.resolveWidgetBankId
import com.pam.recap.domain.model.GmailConnection
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.model.SummaryComparison
import com.pam.recap.domain.model.Transaction
import com.pam.recap.domain.repository.BankChangeBus
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.FinanceRefreshBus
import com.pam.recap.domain.repository.GmailConnectionRepository
import com.pam.recap.domain.repository.ServerFinanceRepository
import com.pam.recap.domain.repository.SessionRepository
import com.pam.recap.domain.repository.TransactionRepository
import com.pam.recap.domain.usecase.ComputeMonthlySummaryUseCase
import com.pam.recap.domain.usecase.ReconnectGmailUseCase
import com.pam.recap.domain.usecase.ResolveInitialMonthUseCase
import com.pam.recap.ui.selection.ActiveBankStore
import com.pam.recap.ui.selection.ActiveMonthStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** FR-28…FR-33 overview state, scoped to one active owner bank (FR-77/78/96/98). */
data class OverviewUiState(
    val isLoading: Boolean = true,
    val month: JakartaMonth? = null,
    /** Active owner banks, in server order; the carousel shows exactly these. */
    val banks: List<BankOption> = emptyList(),
    /** The bank scope shared with Transaksi/Analisis; null only for legacy offline mode. */
    val selectedBankId: String? = null,
    val cards: List<BankCardData> = emptyList(),
    /** Summary of the selected scope; never a different bank than the visible card. */
    val summary: MonthlySummary? = null,
    val comparison: SummaryComparison? = null,
    val recent: List<Transaction> = emptyList(),
    /** Every row of the selected month, kept for tests/diagnostics of the bank scope. */
    val monthTransactions: List<Transaction> = emptyList(),
    val connection: GmailConnection? = null,
    val error: AppError? = null,
    /** Server scope has no active bank yet; Beranda offers Pengaturan → Bank instead of a fake card. */
    val needsBankSetup: Boolean = false,
) {
    val hasData: Boolean get() = summary?.hasData == true
}

/**
 * Overview data source.
 *
 * Server mode reads the owner's active banks first, then one `summary?bankId=` per bank for the
 * selected month and its predecessor. The carousel therefore contains only real banks and real
 * totals: the old synthetic Jago/BRI cards and preview counts are gone (PM review 2026-12-03).
 *
 * Swiping changes only [ActiveBankStore]; the month stays owned by this view model (FR-78), and the
 * category split/recent rows below follow the same bank so figures and drill-downs share one scope.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OverviewViewModel @Inject constructor(
    private val sessions: SessionRepository,
    private val transactions: TransactionRepository,
    private val connections: GmailConnectionRepository,
    private val computeSummary: ComputeMonthlySummaryUseCase,
    private val resolveInitialMonth: ResolveInitialMonthUseCase,
    private val server: ServerFinanceRepository? = null,
    private val reconnectGmail: ReconnectGmailUseCase? = null,
    private val clock: ClockProvider = SystemClockProvider(),
    private val activeMonth: ActiveMonthStore = ActiveMonthStore(),
    private val activeBank: ActiveBankStore = ActiveBankStore(),
) : ViewModel() {

    private val month = MutableStateFlow<JakartaMonth?>(null)
    private val refreshTick = MutableStateFlow(0L)
    private val selectedBankId = MutableStateFlow<String?>(null)

    /** The in-flight write of a swipe/selection to the shared bank store. */
    private var selectBankWrite: Job? = null

    init {
        viewModelScope.launch {
            FinanceRefreshBus.events.collect { event ->
                val owner = sessions.current()?.ownerId
                if (owner == event.ownerId && month.value?.id() == event.monthId) {
                    refreshTick.update { it + 1 }
                }
            }
        }
        viewModelScope.launch {
            // Daftar/Pengaturan changed the bank set: rebuild the carousel, keeping the month.
            BankChangeBus.events.collect { ownerId ->
                if (sessions.current()?.ownerId == ownerId) refreshTick.update { it + 1 }
            }
        }
        viewModelScope.launch {
            // Wait for the signed-in owner instead of reading a snapshot: the shell can build this
            // view model before the session is restored, and a null read used to leave Ringkasan
            // stuck on an unresolved month (same race the Transaksi tab had).
            val ownerId = sessions.observe().filterNotNull().first().ownerId
            // The newest local data may sit outside the rolling year; it is not reachable, so the
            // screenshot/month state starts at the nearest month the product still serves.
            val resolved = window().clamp(resolveInitialMonth(ownerId))
            activeMonth.select(ownerId, resolved)
            month.value = resolved
            reconnectGmail?.let { runCatching { it(ownerId) } }
        }
        // One period across tabs: a month shifted on the Transaksi tab (or a drill-down month the
        // owner picked there) is followed here instead of Ringkasan keeping a private month.
        viewModelScope.launch {
            activeMonth.selection.collect { selection ->
                val picked = selection ?: return@collect
                val ownerId = sessions.current()?.ownerId ?: return@collect
                val pickedMonth = window().clamp(picked.month)
                if (picked.ownerId == ownerId && month.value != pickedMonth) {
                    month.value = pickedMonth
                }
            }
        }
        // One bank across tabs: a chip change on Transaksi is reflected here without a reload of
        // the bank set, and Beranda's swipe publishes back through [selectBank].
        viewModelScope.launch {
            activeBank.selection.collect { selection ->
                val ownerId = sessions.current()?.ownerId ?: return@collect
                if (selection != null && selection.ownerId == ownerId &&
                    selection.bankId != selectedBankId.value
                ) {
                    selectedBankId.value = selection.bankId
                }
            }
        }
    }

    val state: StateFlow<OverviewUiState> = combine(
        sessions.observe().filterNotNull(),
        month.filterNotNull(),
        refreshTick,
    ) { session, selectedMonth, _ -> session.ownerId to selectedMonth }
        .flatMapLatest { (ownerId, selectedMonth) ->
            combine(
                load(ownerId, selectedMonth),
                connections.observe(ownerId),
            ) { loaded, connection -> loaded.copy(connection = connection) }
        }
        .combine(selectedBankId) { loaded, selectedId -> loaded.toUi(selectedId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OverviewUiState())

    /** The rolling one-year window the arrows are bounded by (DRAFT-RET-01/02). */
    fun window(): RetentionWindow = RetentionWindow.of(clock)

    /**
     * Records the card the owner swiped to. Only the bank changes; the month stays as selected
     * (FR-78), so a carousel move can never silently change the period.
     */
    fun selectBank(card: BankCardData) {
        selectedBankId.value = card.bankId
        // Two quick swipes launch two owner lookups; without cancelling the older one the store can
        // receive the earlier bank last and publish it back through the collector, moving the
        // carousel to a bank the owner already left (Xiaomi, 5 Dec 2026).
        selectBankWrite?.cancel()
        selectBankWrite = viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId ?: return@launch
            ensureActive()
            activeBank.select(ownerId, card.bankId, card.bankName)
        }
    }

    /**
     * Applies the bank and month captured by a widget tap (FR-101). The month is clamped to the
     * retention window; a bank that is no longer active is ignored, so the screen keeps the
     * owner's valid scope instead of showing an empty card.
     *
     * Returns false while the overview is still on its loading shell. The caller must retry after
     * cards/banks arrive: consuming the widget scope against an empty card list used to fall back
     * to the first bank (Mandiri) and then mark the scope as applied forever. Returning true means
     * the scope was applied, or that the requested bank/month is definitively unusable.
     */
    suspend fun applyInitialScope(monthId: String?, bankId: String?): Boolean {
        val snapshot = state.value
        if (snapshot.isLoading) return false
        val ownerId = sessions.current()?.ownerId
        var bankReady = true
        // The bank must be committed before the month change starts its reload. The reload reads
        // `activeBank.current()` to choose a card, so selecting the bank afterwards races and can
        // leave the widget's Jago tap showing Mandiri (observed on Xiaomi, 5 Dec 2026).
        bankId?.takeIf { it.isNotBlank() }?.let { requested ->
            val resolved = resolveWidgetBankId(requested, snapshot.banks)
            val card = resolved?.let { id -> snapshot.cards.firstOrNull { it.bankId == id } }
            when {
                // No active bank carries this key (archived/unknown): keep the owner's bank.
                resolved == null -> Unit
                // The bank exists but its card is not in this emission yet. Report not-ready so the
                // caller retries after the cards arrive instead of marking the scope as applied.
                card == null -> bankReady = false
                else -> {
                    selectedBankId.value = card.bankId
                    if (ownerId != null) activeBank.select(ownerId, card.bankId, card.bankName)
                }
            }
        }
        monthId?.takeIf { it.isNotBlank() }?.let { raw ->
            JakartaMonth.parse(raw)?.let { requested ->
                val clamped = window().clamp(requested)
                month.value = clamped
                if (ownerId != null) activeMonth.select(ownerId, clamped)
            }
        }
        return bankReady
    }

    /** Re-emits the month so a failed summary request can be retried without leaving the tab. */
    fun retry() {
        refreshTick.update { it + 1 }
    }

    fun previousMonth() {
        val current = month.value ?: return
        if (!window().canGoEarlier(current)) return
        shiftMonth { it.previous() }
    }

    fun nextMonth() {
        val current = month.value ?: return
        if (!window().canGoLater(current)) return
        shiftMonth { it.next() }
    }

    private fun shiftMonth(transform: (JakartaMonth) -> JakartaMonth) {
        val next = month.value?.let(transform) ?: return
        month.value = next
        viewModelScope.launch { sessions.current()?.ownerId?.let { activeMonth.select(it, next) } }
    }

    private fun load(ownerId: String, selectedMonth: JakartaMonth): Flow<Loaded> {
        val repo = server
        if (repo?.isEnabled != true) return loadOffline(ownerId, selectedMonth)
        return flow {
            emit(Loaded(isLoading = true, month = selectedMonth))
            loadServer(repo, ownerId, selectedMonth)
        }
    }

    /** Legacy/local mode has no bank identity, so it keeps one explicit all-banks card. */
    private fun loadOffline(ownerId: String, selectedMonth: JakartaMonth): Flow<Loaded> =
        transactions.observeMonth(ownerId, selectedMonth).map { rows ->
            val comparison = computeSummary.withComparison(ownerId, selectedMonth)
            selectedBankId.value = null
            Loaded(
                isLoading = false,
                month = selectedMonth,
                banks = emptyList(),
                cards = listOf(
                    buildBankCard(
                        bank = null,
                        month = selectedMonth,
                        summary = comparison.summary,
                        previous = comparison.previousMonth,
                    ),
                ),
                summaries = mapOf(null to comparison.summary),
                comparisons = mapOf(null to comparison),
                rows = rows,
            )
        }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<Loaded>.loadServer(
        repo: ServerFinanceRepository,
        ownerId: String,
        selectedMonth: JakartaMonth,
    ) {
        val banksOutcome = repo.banks(ownerId)
        if (banksOutcome is Outcome.Failure) {
            emit(
                Loaded(
                    isLoading = false,
                    month = selectedMonth,
                    error = banksOutcome.error,
                ),
            )
            return
        }
        val banks = (banksOutcome as Outcome.Success).value
        val rows = loadMonthTransactions(repo, ownerId, selectedMonth)
        val monthRows = (rows as? Outcome.Success)?.value.orEmpty()
        val rowsError = (rows as? Outcome.Failure)?.error

        if (banks.isEmpty()) {
            // No active bank means no per-bank card exists. Do not manufacture an all-bank Home
            // card (FR-98); the screen offers Pengaturan → Bank instead.
            selectedBankId.value = null
            activeBank.clear()
            emit(
                Loaded(
                    isLoading = false,
                    month = selectedMonth,
                    banks = emptyList(),
                    rows = monthRows,
                    error = rowsError,
                    needsBankSetup = true,
                ),
            )
            return
        }

        val cards = mutableListOf<BankCardData>()
        val summaries = mutableMapOf<String?, MonthlySummary>()
        val comparisons = mutableMapOf<String?, SummaryComparison>()
        var firstError: AppError? = null

        banks.forEach { bank ->
            val current = repo.summary(ownerId, selectedMonth, bank.id)
            if (current is Outcome.Failure) {
                if (firstError == null) firstError = current.error
                return@forEach
            }
            val summary = (current as Outcome.Success).value
            val previous = (repo.summary(ownerId, selectedMonth.previous(), bank.id) as? Outcome.Success)
                ?.value
            summaries[bank.id] = summary
            comparisons[bank.id] = SummaryComparison(
                summary = summary,
                previousMonth = previous,
                incomeChange = PercentChange.of(summary.classifiedIncome, previous?.classifiedIncome),
                expenseChange = PercentChange.of(summary.classifiedExpense, previous?.classifiedExpense),
                netChange = PercentChange.of(summary.netCashFlow, previous?.netCashFlow),
            )
            cards += buildBankCard(
                bank = bank,
                month = selectedMonth,
                summary = summary,
                previous = previous,
            )
        }

        // Restore the owner's scope when it is still active; otherwise select the first bank. An
        // explicit all-bank selection from Transaksi cannot be represented by a Home card (FR-98),
        // so Beranda visibly resolves it to a real bank and publishes that scope back.
        val stored = activeBank.current(ownerId)?.bankId
        val resolved = stored?.takeIf { id -> cards.any { it.bankId == id } }
            ?: cards.firstOrNull()?.bankId
        selectedBankId.value = resolved
        if (resolved != null) {
            activeBank.select(
                ownerId,
                resolved,
                banks.firstOrNull { it.id == resolved }?.displayName,
            )
        }

        emit(
            Loaded(
                isLoading = false,
                month = selectedMonth,
                banks = banks,
                cards = cards,
                summaries = summaries,
                comparisons = comparisons,
                rows = monthRows,
                error = firstError ?: rowsError,
            ),
        )
    }

    /**
     * Loads every page of the selected month for accurate recent rows. Bounded so a misbehaving
     * cursor cannot loop forever; the UI still renders the rows fetched.
     */
    private suspend fun loadMonthTransactions(
        repo: ServerFinanceRepository,
        ownerId: String,
        month: JakartaMonth,
    ): Outcome<List<Transaction>> {
        val items = mutableListOf<Transaction>()
        var cursor: String? = null
        repeat(MONTH_PAGE_LIMIT) {
            when (val page = repo.listMonth(ownerId, month, limit = MONTH_PAGE_SIZE, cursor = cursor)) {
                is Outcome.Failure -> return page
                is Outcome.Success -> {
                    items += page.value.items
                    cursor = page.value.nextCursor
                    if (cursor == null || page.value.items.isEmpty()) return Outcome.Success(items)
                }
            }
        }
        return Outcome.Success(items)
    }

    private data class Loaded(
        val isLoading: Boolean,
        val month: JakartaMonth,
        val banks: List<BankOption> = emptyList(),
        val cards: List<BankCardData> = emptyList(),
        val summaries: Map<String?, MonthlySummary> = emptyMap(),
        val comparisons: Map<String?, SummaryComparison> = emptyMap(),
        val rows: List<Transaction> = emptyList(),
        val connection: GmailConnection? = null,
        val error: AppError? = null,
        val needsBankSetup: Boolean = false,
    ) {
        fun toUi(requestedBankId: String?): OverviewUiState {
            val resolved = when {
                requestedBankId != null && cards.any { it.bankId == requestedBankId } -> requestedBankId
                cards.isNotEmpty() -> cards.first().bankId
                else -> null
            }
            val scopedRows = if (resolved == null) {
                rows
            } else {
                rows.filter { it.bankId == resolved }
            }
            return OverviewUiState(
                isLoading = isLoading,
                month = month,
                banks = banks,
                selectedBankId = resolved,
                cards = cards,
                summary = summaries[resolved],
                comparison = comparisons[resolved],
                recent = scopedRows.sortedByDescending { it.eventAt }.take(RECENT_COUNT),
                monthTransactions = rows,
                connection = connection,
                error = error,
                needsBankSetup = needsBankSetup,
            )
        }
    }

    private companion object {
        const val MONTH_PAGE_SIZE = 200
        const val MONTH_PAGE_LIMIT = 10
        const val RECENT_COUNT = 3
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
