package com.pam.recap.ui.feature.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.time.ClockProvider
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.core.time.RetentionWindow
import com.pam.recap.core.time.SystemClockProvider
import com.pam.recap.core.time.toJakartaLocalDate
import com.pam.recap.domain.model.Category
import com.pam.recap.domain.model.Direction
import com.pam.recap.domain.model.Transaction
import com.pam.recap.domain.model.TransactionFilter
import com.pam.recap.domain.model.TransactionSource
import com.pam.recap.domain.repository.BankChangeBus
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.FinanceRefreshBus
import com.pam.recap.domain.repository.ServerCategoryJob
import com.pam.recap.domain.repository.ServerFinanceRepository
import com.pam.recap.domain.repository.SessionRepository
import com.pam.recap.domain.repository.TransactionRepository
import com.pam.recap.domain.usecase.AutoCategoryUseCase
import com.pam.recap.domain.usecase.CategorySweepResult
import com.pam.recap.domain.usecase.ResolveInitialMonthUseCase
import com.pam.recap.ui.components.DayStripCell
import com.pam.recap.ui.selection.ActiveBankStore
import com.pam.recap.ui.selection.ActiveMonthStore
import com.pam.recap.ui.util.PamDateFormat
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One server page is 50 rows, matching the S2.4 contract's page budget. */
internal const val TRANSACTIONS_PAGE_SIZE = 50

/** Filters and results for the transaction list (FR-27). */
data class TransactionsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val month: JakartaMonth? = null,
    val selectedDay: LocalDate? = null,
    val category: Category? = null,
    val direction: Direction? = null,
    /** Active owner banks offered by the bank chip; empty in legacy/offline mode. */
    val banks: List<BankOption> = emptyList(),
    /** The selected owner bank; null is the explicit "Semua bank" filter. */
    val bankId: String? = null,
    /**
     * Manual vs bank email. In server mode this is the contract's `source` predicate, so paging
     * continues inside the filtered set; the legacy/Room path still narrows the loaded rows.
     */
    val source: TransactionSource? = null,
    val query: String = "",
    val items: List<Transaction> = emptyList(),
    val monthTransactionCount: Int = 0,
    val days: List<DayStripCell> = emptyList(),
    val error: com.pam.recap.core.result.AppError? = null,
    val isClassifying: Boolean = false,
    val classificationStatus: String? = null,
    val classificationError: AppError? = null,
    /**
     * Stable reason codes returned by the category-job API for rows that ended NEEDS_REVIEW or
     * FAILED ("merchant_not_identifiable", "merchant_missing", "unsafe_merchant", ...). The screen
     * maps each code to localized copy; the codes themselves are never shown to the owner.
     */
    val classificationReviewReasons: List<String> = emptyList(),
    val classificationReviewCount: Int = 0,
    val classificationProvisional: Int = 0,
    /** Progress of the owner-triggered sweep, so a long run never looks frozen. */
    val classificationProcessed: Int = 0,
    val classificationTotal: Int = 0,
    /** The classifier purpose itself is missing; the screen points at the Settings switch. */
    val classificationConsentRequired: Boolean = false,
    /** Server mode pages the month instead of reading one local snapshot (S2.4). */
    val isServerMode: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val loadMoreError: AppError? = null,
    /** Rows the server examined for this page and whether its scan cap cut the matches. */
    val scanned: Int = 0,
    val truncated: Boolean = false,
) {
    /**
     * Rows that survive the source chip. The other predicates are already applied by the query
     * (locally or by the server), so this is the only dimension filtered at render time.
     */
    val visibleItems: List<Transaction>
        get() = if (source == null) items else items.filter { it.source == source }

    /** FR-20: "no data for the month" and "nothing matches the filter" are different states. */
    val isEmptyMonth: Boolean get() = !isLoading && monthTransactionCount == 0 && !hasMore && !isFiltered

    val isNoMatch: Boolean
        get() = !isLoading && visibleItems.isEmpty() && (isFiltered || monthTransactionCount > 0)

    /** True when any predicate other than the month narrows the result, locally or server-side. */
    val isFiltered: Boolean
        get() = query.isNotBlank() || category != null || direction != null ||
            selectedDay != null || source != null || bankId != null
}

/**
 * One monthly collection drives the whole screen: the day strip, the count that distinguishes
 * "empty month" from "no match", and the filtered list.
 *
 * Two rendering paths share that contract:
 *  - legacy/Room: one local monthly snapshot filtered in memory (kept exactly as before);
 *  - server (S2.4): cursor pages from `searchMonth`, appended on demand, with query/month/
 *    category/direction changes starting a new generation so a slow response can never
 *    overwrite a newer result.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessions: SessionRepository,
    private val transactions: TransactionRepository,
    private val resolveInitialMonth: ResolveInitialMonthUseCase,
    private val activeMonth: ActiveMonthStore = ActiveMonthStore(),
    private val clock: ClockProvider = SystemClockProvider(),
    private val server: ServerFinanceRepository? = null,
    private val autoCategory: AutoCategoryUseCase? = null,
    private val activeBank: ActiveBankStore = ActiveBankStore(),
) : ViewModel() {

    private val month = MutableStateFlow<JakartaMonth?>(null)
    private val selectedDay = MutableStateFlow<LocalDate?>(savedStateHandle.dayArgument())
    private val category = MutableStateFlow(
        savedStateHandle.get<String>("categoryCode")?.let(Category::fromCode),
    )
    private val direction = MutableStateFlow(
        savedStateHandle.get<String>("direction")?.let { runCatching { Direction.valueOf(it) }.getOrNull() },
    )
    private val bank = MutableStateFlow(savedStateHandle.get<String>("bank"))
    private val banks = MutableStateFlow<List<BankOption>>(emptyList())
    private val banksRefreshTick = MutableStateFlow(0L)
    private val source = MutableStateFlow<TransactionSource?>(null)
    private val query = MutableStateFlow("")
    private val refreshTick = MutableStateFlow(0L)
    private val classification = MutableStateFlow(ClassificationState())

    private val _state = MutableStateFlow(TransactionsUiState())
    val state: StateFlow<TransactionsUiState> = _state.asStateFlow()

    /**
     * The filters this instance was *created* with, i.e. the ones a Ringkasan drill-down carried in
     * its route. The screen uses them to decide that clearing the last one should leave through the
     * existing back stack instead of leaving an unfiltered list under a filtered route.
     */
    val carriedFilters: Set<ActiveTransactionFilter> = buildSet {
        if (category.value != null) add(ActiveTransactionFilter.CATEGORY)
        if (direction.value != null) add(ActiveTransactionFilter.DIRECTION)
        if (selectedDay.value != null) add(ActiveTransactionFilter.DAY)
        if (bank.value != null) add(ActiveTransactionFilter.BANK)
    }

    /** Bumped for every month/query/category/direction/day/owner change. */
    private val generation = AtomicLong(0)

    private var loadJob: Job? = null

    /** The cursor returned with the last page, valid only for [serverPageKey]. */
    private var serverCursor: String? = null

    /** Exact server query the cursor belongs to; a mismatch drops the cursor (S2.4). */
    private var serverPageKey: ServerPageKey? = null

    /** code -> server category id, so the UI enum can drive the server filter. */
    private var categoryIdsByCode: Map<String, String>? = null
    private var categoryIdsOwner: String? = null

    /** Owner whose rows are currently rendered; a different owner must never reuse them. */
    private var renderedOwnerId: String? = null

    private data class ServerPageKey(
        val ownerId: String,
        val monthId: String,
        val query: String,
        val categoryId: String?,
        val direction: String?,
        val bankId: String?,
        val source: String?,
        /** The server folds the day into its cursor scope, so it is part of the key. */
        val day: LocalDate?,
    )

    private data class ScreenFilters(
        val month: JakartaMonth,
        val day: LocalDate?,
        val category: Category?,
        val direction: Direction?,
        val query: String,
        val bankId: String?,
        val source: TransactionSource?,
    )

    private data class QueryInput(
        val ownerId: String,
        val month: JakartaMonth,
        val day: LocalDate?,
        val category: Category?,
        val direction: Direction?,
        val query: String,
        val bankId: String?,
        val source: TransactionSource?,
    )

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
            classification.collect { classifier ->
                _state.update {
                    it.copy(
                        isClassifying = classifier.isRunning,
                        classificationStatus = classifier.status,
                        classificationError = classifier.error,
                        classificationReviewReasons = classifier.reviewReasons,
                        classificationReviewCount = classifier.reviewCount,
                        classificationProvisional = classifier.provisional,
                        classificationProcessed = classifier.processed,
                        classificationTotal = classifier.total,
                        classificationConsentRequired = classifier.consentRequired,
                    )
                }
            }
        }
        viewModelScope.launch {
            // The chip is published immediately for feedback; in server mode the filter combine
            // below also restarts the page so the predicate is applied by the server.
            source.collect { value -> _state.update { it.copy(source = value) } }
        }
        viewModelScope.launch {
            // Pengaturan → Bank changed the set; reload the chip options. A now-archived bank is
            // reset to "Semua bank" so a stale id is never sent to the server.
            BankChangeBus.events.collect { ownerId ->
                if (sessions.current()?.ownerId == ownerId) {
                    banksRefreshTick.update { it + 1 }
                }
            }
        }
        viewModelScope.launch {
            combine(
                sessions.observe().filterNotNull(),
                banksRefreshTick,
            ) { session, _ -> session.ownerId }
                .collect { ownerId ->
                    val repo = server
                    if (repo?.isEnabled != true) {
                        banks.value = emptyList()
                        return@collect
                    }
                    when (val result = repo.banks(ownerId)) {
                        is Outcome.Success -> {
                            banks.value = result.value
                            val activeIds = result.value.map { it.id }.toSet()
                            val selected = bank.value
                            if (selected != null && selected !in activeIds) {
                                bank.value = null
                                activeBank.select(ownerId, null, null)
                            }
                        }
                        is Outcome.Failure -> banks.value = emptyList()
                    }
                }
        }
        viewModelScope.launch {
            banks.collect { list -> _state.update { it.copy(banks = list) } }
        }
        viewModelScope.launch {
            val filters = combine(
                combine(
                    month.filterNotNull(),
                    selectedDay,
                    category,
                    direction,
                    query,
                ) { selectedMonth, day, cat, dir, text ->
                    ScreenFilters(selectedMonth, day, cat, dir, text, bankId = null, source = null)
                },
                combine(bank, source) { bankId, selectedSource -> bankId to selectedSource },
            ) { screen, (bankId, selectedSource) ->
                screen.copy(bankId = bankId, source = selectedSource)
            }
            combine(sessions.observe().filterNotNull(), filters, refreshTick) { session, screen, _ ->
                QueryInput(
                    ownerId = session.ownerId,
                    month = screen.month,
                    day = screen.day,
                    category = screen.category,
                    direction = screen.direction,
                    query = screen.query,
                    bankId = screen.bankId,
                    source = screen.source,
                )
            }.collect { input -> requestLoad(input) }
        }
        val requestedMonth = savedStateHandle.get<String>("monthId")
            ?.let(JakartaMonth::parse)
            // A route is not a way around the retention window: an out-of-window `monthId` lands on
            // the nearest reachable month instead of producing an `outside_retention` request.
            ?.let { window().clamp(it) }
        viewModelScope.launch {
            if (requestedMonth != null) {
                // A drill-down ("Lihat semua" / category shortcut) carries its own explicit month.
                // Validate the carried day before publishing the month so the filters combine can
                // never emit a `month + out-of-month day` query.
                selectedDay.value = selectedDay.value?.takeIf {
                    isDayInMonthAndRetention(it, requestedMonth, window(), today())
                }
                month.value = requestedMonth
                return@launch
            }
            // The tab opens on the month the owner is already looking at. Waiting for the session
            // (instead of reading a snapshot) removes the cold-start race that left the tab on a
            // null month with an empty list (UAT 24 Nov, S2.P0 nav).
            val ownerId = sessions.observe().filterNotNull().first().ownerId
            val resolved = window().clamp(activeMonth.current(ownerId) ?: resolveInitialMonth(ownerId))
            selectedDay.value = selectedDay.value?.takeIf {
                isDayInMonthAndRetention(it, resolved, window(), today())
            }
            month.value = resolved
        }
        // One period across tabs: a month chosen on Ringkasan (or below) is followed here, and a
        // month changed in this list is published back for the other screen.
        viewModelScope.launch {
            activeMonth.selection.collect { selection ->
                val picked = selection ?: return@collect
                val ownerId = sessions.current()?.ownerId ?: return@collect
                if (picked.ownerId != ownerId) return@collect
                val pickedMonth = window().clamp(picked.month)
                if (month.value != pickedMonth && requestedMonth == null) {
                    // Drop the old period's day first so no `new month + old day` query is built.
                    selectedDay.value = selectedDay.value?.takeIf { dayInMonth(it, pickedMonth) }
                    month.value = pickedMonth
                }
            }
        }
        // One bank across tabs. A drill-down carries its bank in the route; a tab follows the card
        // the owner last looked at, and an explicit chip change publishes back to the other screens.
        viewModelScope.launch {
            val ownerId = sessions.observe().filterNotNull().first().ownerId
            val routeBank = savedStateHandle.get<String>("bank")
            if (routeBank != null) {
                bank.value = routeBank
                activeBank.select(ownerId, routeBank, null)
            } else {
                val stored = activeBank.current(ownerId)
                if (stored != null && stored.bankId != bank.value) bank.value = stored.bankId
            }
            activeBank.selection.collect { selection ->
                val currentOwner = sessions.current()?.ownerId ?: return@collect
                if (selection != null && selection.ownerId == currentOwner &&
                    selection.bankId != bank.value
                ) {
                    bank.value = selection.bankId
                }
            }
        }
    }

    private fun requestLoad(input: QueryInput) {
        val requestGeneration = generation.incrementAndGet()
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (server?.isEnabled == true) {
                loadServerPage(input, requestGeneration)
            } else {
                loadLocalSnapshot(input)
            }
        }
    }

    /**
     * Legacy path: one Room snapshot, filtered in memory exactly as before. Collecting here (not
     * in a `flatMapLatest`) keeps the live monthly observation and its local filter semantics.
     */
    private suspend fun loadLocalSnapshot(input: QueryInput) {
        serverCursor = null
        serverPageKey = null
        renderedOwnerId = input.ownerId
        _state.update {
            it.copy(
                isServerMode = false,
                month = input.month,
                selectedDay = input.day,
                category = input.category,
                direction = input.direction,
                bankId = input.bankId,
                query = input.query,
                error = null,
                loadMoreError = null,
                hasMore = false,
                isLoadingMore = false,
                isRefreshing = false,
            )
        }
        transactions.observeMonth(input.ownerId, input.month, TransactionFilter(month = input.month))
            .collect { all -> _state.value = renderLocal(input, all) }
    }

    private fun renderLocal(input: QueryInput, all: List<Transaction>): TransactionsUiState {
        // Month-level counts and the day strip follow the same bank scope as the rows, so an empty
        // bank cannot masquerade as an empty month (FR-20/FR-96).
        val scoped = if (input.bankId == null) all else all.filter { it.bankId == input.bankId }
        val filtered = scoped.filter { matches(it, input) }
        val days = scoped.groupBy { PamDateFormat.localDateTime(it.eventAt).toLocalDate() }
            .toSortedMap(reverseOrder())
            .map { (date, rows) -> date.toCell(rows.size) }
        val classifier = classification.value
        return TransactionsUiState(
            isLoading = false,
            month = input.month,
            selectedDay = input.day,
            category = input.category,
            direction = input.direction,
            banks = banks.value,
            bankId = input.bankId,
            source = source.value,
            query = input.query,
            items = filtered,
            monthTransactionCount = scoped.size,
            days = days,
            isClassifying = classifier.isRunning,
            classificationStatus = classifier.status,
            classificationError = classifier.error,
            classificationReviewReasons = classifier.reviewReasons,
            classificationReviewCount = classifier.reviewCount,
            classificationProvisional = classifier.provisional,
            classificationProcessed = classifier.processed,
            classificationTotal = classifier.total,
            classificationConsentRequired = classifier.consentRequired,
        )
    }

    /**
     * Server path: page 1 of the exact query, keeping the previous rows visible meanwhile. The
     * generation check after every suspension drops a response whose query is already stale.
     */
    private suspend fun loadServerPage(input: QueryInput, requestGeneration: Long) {
        val repo = server ?: return
        serverCursor = null
        serverPageKey = null
        val previous = _state.value
        // An owner switch is a hard reset: the previous owner's rows must never stay on screen.
        val sameOwner = renderedOwnerId == input.ownerId
        // A day change is a different dataset: keeping the previous day's rows under the new day
        // chip would display rows the filter says are excluded. Other filter changes keep the old
        // rows visible while the same month reloads.
        val keepPrevious =
            sameOwner && previous.month == input.month && previous.selectedDay == input.day &&
                previous.items.isNotEmpty()
        renderedOwnerId = input.ownerId
        _state.value = previous.copy(
            isLoading = !keepPrevious,
            isRefreshing = keepPrevious,
            isServerMode = true,
            month = input.month,
            selectedDay = input.day,
            category = input.category,
            direction = input.direction,
            banks = banks.value,
            bankId = input.bankId,
            query = input.query,
            error = null,
            loadMoreError = null,
            hasMore = false,
            isLoadingMore = false,
            // Same-month owner switch: nothing from the previous owner may stay on screen.
            items = if (keepPrevious) previous.items else emptyList(),
            monthTransactionCount = if (keepPrevious) previous.monthTransactionCount else 0,
            days = if (keepPrevious) previous.days else emptyList(),
        )

        val categoryId = if (input.category == null) {
            null
        } else {
            when (val resolved = resolveCategoryId(repo, input.ownerId, input.category)) {
                is CategoryResolution.Failed -> {
                    if (requestGeneration != generation.get()) return
                    // A category list that could not be read is a connection problem, not a
                    // missing filter: keep the provider's error so the retry copy stays honest.
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = resolved.error,
                            items = if (keepPrevious) it.items else emptyList(),
                            hasMore = false,
                        )
                    }
                    return
                }
                is CategoryResolution.Ready -> {
                    if (requestGeneration != generation.get()) return
                    if (resolved.id == null) {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = AppError.NotFound("server_category_filter_unavailable"),
                                items = if (keepPrevious) it.items else emptyList(),
                                hasMore = false,
                            )
                        }
                        return
                    }
                    resolved.id
                }
            }
        }

        val page = repo.searchMonth(
            ownerId = input.ownerId,
            month = input.month,
            query = input.query.trim(),
            categoryId = categoryId,
            direction = input.direction?.name,
            limit = TRANSACTIONS_PAGE_SIZE,
            cursor = null,
            bankId = input.bankId,
            source = input.source?.name,
            day = input.day,
        )
        if (requestGeneration != generation.get()) return

        when (page) {
            is Outcome.Failure -> _state.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = page.error,
                    items = if (keepPrevious) it.items else emptyList(),
                    hasMore = false,
                    scanned = 0,
                    truncated = false,
                )
            }

            is Outcome.Success -> {
                val key = ServerPageKey(
                    ownerId = input.ownerId,
                    monthId = input.month.id(),
                    query = input.query.trim(),
                    categoryId = categoryId,
                    direction = input.direction?.name,
                    bankId = input.bankId,
                    source = input.source?.name,
                    day = input.day,
                )
                serverPageKey = key
                serverCursor = page.value.nextCursor
                _state.value = renderServer(
                    input = input,
                    allItems = page.value.items.distinctBy { it.id },
                    hasMore = page.value.nextCursor != null,
                    isLoadingMore = false,
                    loadMoreError = null,
                    scanned = page.value.scanned,
                    truncated = page.value.truncated,
                )
            }
        }
    }

    /** Appends the next server page once; a new query generation makes any in-flight page inert. */
    fun loadMore() {
        val repo = server ?: return
        val current = _state.value
        val key = serverPageKey ?: return
        val cursor = serverCursor ?: return
        val month = current.month ?: return
        if (key.monthId != month.id()) return
        // The cursor belongs to the exact day-filtered query; a chip change may have raced it.
        if (key.day != current.selectedDay) return
        if (!current.isServerMode || !current.hasMore || current.isLoadingMore || current.isLoading) return
        if (current.isRefreshing) return

        val requestGeneration = generation.get()
        _state.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId ?: return@launch
            if (key.ownerId != ownerId) return@launch
            val page = repo.searchMonth(
                ownerId = ownerId,
                month = month,
                query = key.query,
                categoryId = key.categoryId,
                direction = key.direction,
                limit = TRANSACTIONS_PAGE_SIZE,
                cursor = cursor,
                bankId = key.bankId,
                source = key.source,
                day = key.day,
            )
            if (requestGeneration != generation.get()) return@launch
            when (page) {
                is Outcome.Failure -> _state.update {
                    it.copy(isLoadingMore = false, loadMoreError = page.error)
                }

                is Outcome.Success -> {
                    if (requestGeneration != generation.get()) return@launch
                    serverCursor = page.value.nextCursor
                    val merged = (_state.value.items + page.value.items).distinctBy { it.id }
                    _state.value = renderServer(
                        input = QueryInput(
                            ownerId = key.ownerId,
                            month = current.month ?: return@launch,
                            day = key.day,
                            category = current.category,
                            direction = current.direction,
                            query = current.query,
                            bankId = key.bankId,
                            source = current.source,
                        ),
                        allItems = merged,
                        hasMore = page.value.nextCursor != null,
                        isLoadingMore = false,
                        loadMoreError = null,
                        scanned = current.scanned + page.value.scanned,
                        truncated = current.truncated || page.value.truncated,
                    )
                }
            }
        }
    }

    /** Retries the page that failed; the query generation is unchanged, so the cursor stays valid. */
    fun retry() {
        refreshTick.update { it + 1 }
    }

    /**
     * FR-26 follow-up: after a manual row was saved, reload page one of that month so the new row
     * shows up immediately. The month/day/category/search state is untouched — only the data is
     * re-fetched — and it is a no-op when the list is already showing another month.
     *
     * The [FinanceRefreshBus] event normally does this; this path keeps the list correct when the
     * event was emitted while this screen had no collector (e.g. it was recreated on the way back)
     * and makes the save→list hand-off deterministic through the navigation result.
     */
    fun refreshAfterSave(monthId: String) {
        if (month.value?.id() != monthId) return
        refreshTick.update { it + 1 }
    }

    /** Clears the footer error and retries the same page (the cursor is unchanged). */
    fun retryLoadMore() {
        if (_state.value.loadMoreError == null) return
        _state.update { it.copy(loadMoreError = null) }
        loadMore()
    }

    private fun renderServer(
        input: QueryInput,
        allItems: List<Transaction>,
        hasMore: Boolean,
        isLoadingMore: Boolean,
        loadMoreError: AppError?,
        scanned: Int,
        truncated: Boolean,
    ): TransactionsUiState {
        val days = allItems.groupBy { PamDateFormat.localDateTime(it.eventAt).toLocalDate() }
            .toSortedMap(reverseOrder())
            .map { (date, rows) -> date.toCell(rows.size) }
        val classifier = classification.value
        return TransactionsUiState(
            isLoading = false,
            isRefreshing = false,
            month = input.month,
            selectedDay = input.day,
            category = input.category,
            direction = input.direction,
            banks = banks.value,
            bankId = input.bankId,
            source = source.value,
            query = input.query,
            // The server already applied `day` before paging, so every returned row belongs to
            // the picked date and no local filter may shrink a page (that would corrupt paging).
            items = allItems,
            monthTransactionCount = allItems.size,
            days = days,
            isClassifying = classifier.isRunning,
            classificationStatus = classifier.status,
            classificationError = classifier.error,
            classificationReviewReasons = classifier.reviewReasons,
            classificationReviewCount = classifier.reviewCount,
            classificationProvisional = classifier.provisional,
            classificationProcessed = classifier.processed,
            classificationTotal = classifier.total,
            classificationConsentRequired = classifier.consentRequired,
            isServerMode = true,
            isLoadingMore = isLoadingMore,
            hasMore = hasMore,
            loadMoreError = loadMoreError,
            scanned = scanned,
            truncated = truncated,
        )
    }

    /** A failed category read and a code missing from a successful read are different outcomes. */
    private sealed interface CategoryResolution {
        data class Ready(val id: String?) : CategoryResolution
        data class Failed(val error: AppError) : CategoryResolution
    }

    private suspend fun resolveCategoryId(
        repo: ServerFinanceRepository,
        ownerId: String,
        category: Category,
    ): CategoryResolution {
        val cached = categoryIdsByCode
        if (cached != null && categoryIdsOwner == ownerId) {
            return CategoryResolution.Ready(cached[category.code])
        }
        val categories = when (val result = repo.categories(ownerId)) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> return CategoryResolution.Failed(result.error)
        }
        val map = categories.associate { it.code to it.id }
        categoryIdsByCode = map
        categoryIdsOwner = ownerId
        return CategoryResolution.Ready(map[category.code])
    }

    /** Requests Azure for at most five visible, eligible uncategorized rows. */
    fun dismissClassification() {
        classification.update { if (it.isRunning) it else ClassificationState() }
    }

    /**
     * Sweeps every eligible uncategorized row in the rolling year, five ids per request. The previous
     * implementation looked only at the loaded page and stopped after five rows, so the rest of the
     * month silently stayed uncategorized. Progress is observable and the run can be retried.
     */
    fun classifyUncategorized() {
        if (classification.value.isRunning) return
        val sweep = autoCategory
        if (sweep == null || server?.isEnabled != true) {
            classification.value = ClassificationState(error = AppError.Configuration("backend_disabled"))
            return
        }
        // Reserve the single run before the first suspension so rapid taps cannot stack scans.
        classification.value = ClassificationState(isRunning = true)
        viewModelScope.launch {
            val owner = sessions.current()?.ownerId
            if (owner == null) {
                classification.value = ClassificationState(error = AppError.Validation(AppErrorRules.NOT_SIGNED_IN))
                return@launch
            }
            when (val result = sweep.classifyAll(owner) { processed, total ->
                classification.update { it.copy(processed = processed, total = total) }
            }) {
                is Outcome.Failure -> {
                    val needsConsent = (result.error as? AppError.Validation)?.rule ==
                        "ai_category_consent_required"
                    classification.value = ClassificationState(
                        error = if (needsConsent) null else result.error,
                        consentRequired = needsConsent,
                    )
                }
                is Outcome.Success -> {
                    val sweepResult = result.value
                    refreshTick.update { it + 1 }
                    classification.value = fromSweep(sweepResult)
                }
            }
        }
    }

    private fun fromSweep(result: CategorySweepResult): ClassificationState {
        val visibleUncategorized = state.value.items.filter { it.category == Category.UNCATEGORIZED }
        val status = when {
            result.total == 0 && visibleUncategorized.isEmpty() -> "no_eligible_transactions"
            // A locally created uncategorized row is not server-known yet; an explicitly manual
            // "uncategorized" decision is intentionally excluded from AI, so the copy differs.
            result.total == 0 && visibleUncategorized.all {
                it.source == com.pam.recap.domain.model.TransactionSource.MANUAL
            } -> "none_manual_uncategorized"
            // Remaining rows are either already-reviewed by AI or still uploading; neither is new
            // work, so never claim a fresh classification run happened.
            result.total == 0 -> "nothing_new"
            result.stoppedError != null -> "partial"
            result.failed > 0 -> "failed"
            result.processed > result.classified + result.needsReview -> "pending"
            result.needsReview > 0 && result.classified > 0 -> "done_with_review"
            result.needsReview > 0 -> "review_only"
            else -> "done"
        }
        return ClassificationState(
            status = status,
            error = result.stoppedError,
            reviewReasons = result.reviewReasons,
            reviewCount = result.needsReview,
            provisional = result.provisional,
            processed = result.processed,
            total = result.total,
        )
    }

    private data class ClassificationState(
        val isRunning: Boolean = false,
        val status: String? = null,
        val error: AppError? = null,
        val reviewReasons: List<String> = emptyList(),
        val reviewCount: Int = 0,
        val provisional: Int = 0,
        val processed: Int = 0,
        val total: Int = 0,
        val consentRequired: Boolean = false,
    )

    /** The rolling one-year window the arrows are bounded by (DRAFT-RET-01/02). */
    fun window(): RetentionWindow = RetentionWindow.of(clock)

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
        // Clear a day from the old month before publishing the new period: one valid state change
        // at a time, instead of briefly building `new month + old day`, which the contract rejects.
        selectedDay.value = selectedDay.value?.takeIf { dayInMonth(it, next) }
        month.value = next
        viewModelScope.launch { sessions.current()?.ownerId?.let { activeMonth.select(it, next) } }
    }

    /** Today on the owner's Jakarta clock, matching the retention window's own boundary math. */
    fun today(): LocalDate = clock.now().toJakartaLocalDate()

    /**
     * The dates the picker may offer: inside the displayed month, inside the rolling retention
     * window, and never in the future. Null when the month itself has no reachable day.
     */
    fun selectableDayRange(): ClosedRange<LocalDate>? {
        val month = month.value ?: return null
        val period = YearMonth.of(month.year, month.month)
        val today = today()
        val first = maxOf(period.atDay(1), today.minusYears(1))
        val last = minOf(period.atEndOfMonth(), today)
        return if (first <= last) first..last else null
    }

    fun selectDay(day: LocalDate?) {
        if (day != null) {
            val month = month.value ?: return
            // Defensive: the picker is already bounded, but a route/restored argument is untrusted.
            if (!isDayInMonthAndRetention(day, month, window(), today())) return
        }
        selectedDay.value = if (selectedDay.value == day) null else day
    }

    fun selectCategory(category: Category?) {
        this.category.value = category
    }

    fun selectDirection(direction: Direction?) {
        this.direction.value = if (this.direction.value == direction) null else direction
    }

    /** Cycles Semua → Manual → Email → Semua; re-renders from the rows already loaded. */
    fun selectSource(value: TransactionSource?) {
        this.source.value = if (this.source.value == value) null else value
    }

    fun setQuery(value: String) {
        query.value = value
    }

    /** Picks one active bank or "Semua bank"; the selection is shared with Beranda/Analisis. */
    fun selectBank(bankId: String?) {
        bank.value = bankId
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId ?: return@launch
            activeBank.select(
                ownerId,
                bankId,
                banks.value.firstOrNull { it.id == bankId }?.displayName,
            )
        }
    }

    fun clearFilters() {
        selectedDay.value = null
        category.value = null
        direction.value = null
        source.value = null
        query.value = ""
        bank.value = null
        viewModelScope.launch {
            sessions.current()?.ownerId?.let { activeBank.select(it, null, null) }
        }
    }

    private fun matches(transaction: Transaction, input: QueryInput): Boolean {
        if (input.bankId != null && transaction.bankId != input.bankId) return false
        if (input.category != null && transaction.category != input.category) return false
        if (input.direction != null && transaction.direction != input.direction) return false
        if (input.day != null &&
            PamDateFormat.localDateTime(transaction.eventAt).toLocalDate() != input.day
        ) {
            return false
        }
        if (input.query.isBlank()) return true
        val needle = input.query.trim().lowercase()
        return transaction.description.lowercase().contains(needle) ||
            transaction.merchantLabel?.lowercase()?.contains(needle) == true
    }

    private fun LocalDate.toCell(count: Int): DayStripCell {
        val today = LocalDate.now(ZoneId.of(JakartaMonth.ZONE.id))
        return DayStripCell(
            date = this,
            weekdayLabel = format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())),
            dayLabel = format(DateTimeFormatter.ofPattern("d", Locale.getDefault())),
            hasData = count > 0,
            contentDescription = format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
            // Cells are built from the selected month, so this can only be true when today
            // actually belongs to that month (C2-6).
            isToday = this == today,
        )
    }

    private fun MutableStateFlow<JakartaMonth?>.updateValue(transform: (JakartaMonth?) -> JakartaMonth?) {
        value = transform(value)
    }

    private fun SavedStateHandle.dayArgument(): LocalDate? =
        get<String>("dayIso")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
}

/** True when [day] belongs to [month]. */
internal fun dayInMonth(day: LocalDate, month: JakartaMonth): Boolean =
    day.year == month.year && day.monthValue == month.month

/**
 * The date contract for FR-27: a day is selectable only inside the displayed month, at or after
 * the rolling one-year floor (`today - 1 year`, matching [RetentionWindow]) and never in the
 * future. The server enforces the same rules with `outside_retention`/`day_outside_month`.
 */
internal fun isDayInMonthAndRetention(
    day: LocalDate,
    month: JakartaMonth,
    window: RetentionWindow,
    today: LocalDate,
): Boolean {
    if (!dayInMonth(day, month)) return false
    if (day > today) return false
    if (day < today.minusYears(1)) return false
    // The window itself is month-granular; also reject a month it does not serve at all.
    return window.contains(JakartaMonth(day.year, day.monthValue))
}

/**
 * Distinct API reason codes that explain why category jobs could not become a category. The list
 * is sorted so the same result always renders the same way; blank codes (older servers) are
 * dropped and the screen falls back to the plain classified/needsReview/failed counter.
 */
internal fun reviewReasonCodes(jobs: List<ServerCategoryJob>): List<String> =
    jobs.asSequence()
        .filter { it.state == "NEEDS_REVIEW" || it.state == "FAILED" }
        .mapNotNull { job -> job.reasonCode?.takeIf { it.isNotBlank() } ?: job.errorCode?.takeIf { it.isNotBlank() } }
        .distinct()
        .sorted()
        .toList()

/**
 * True when a stored merchant label only carries a reference/account number (digits plus
 * separators) instead of a merchant name. Livin bill-payment emails put a reference number in
 * their "Merchant" slot, so the app must not present that value as if it were a merchant name.
 */
internal fun isReferenceMerchantLabel(raw: String?): Boolean {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return false
    var digits = 0
    for (c in trimmed) {
        when {
            c in '0'..'9' -> digits++
            c == ' ' || c == '-' || c == '.' || c == '/' -> Unit
            else -> return false
        }
    }
    return digits > 0
}
