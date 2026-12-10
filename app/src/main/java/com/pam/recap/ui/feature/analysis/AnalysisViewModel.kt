package com.pam.recap.ui.feature.analysis

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.time.ClockProvider
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.core.time.RetentionWindow
import com.pam.recap.core.time.SystemClockProvider
import com.pam.recap.domain.model.Analysis
import com.pam.recap.domain.model.ConsentPurpose
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.model.ValidationOutcome
import com.pam.recap.domain.repository.AnalysisRepository
import com.pam.recap.domain.repository.BankChangeBus
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.FinanceRefreshBus
import com.pam.recap.domain.repository.ConsentRepository
import com.pam.recap.domain.repository.ServerAnalysis
import com.pam.recap.domain.repository.ServerAnalysisRepository
import com.pam.recap.domain.repository.ServerFinanceRepository
import com.pam.recap.domain.repository.SessionRepository
import com.pam.recap.domain.usecase.ComputeMonthlySummaryUseCase
import com.pam.recap.domain.usecase.RequestAnalysisUseCase
import com.pam.recap.domain.usecase.ResolveInitialMonthUseCase
import com.pam.recap.ui.selection.ActiveBankStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** FR-34…FR-41 analysis surface state. */
data class AnalysisUiState(
    val isLoading: Boolean = true,
    val month: JakartaMonth? = null,
    /** Active owner banks; the analysis scope mirrors Beranda/Transaksi (FR-95/FR-103). */
    val banks: List<BankOption> = emptyList(),
    val bankId: String? = null,
    val bankName: String? = null,
    val summary: MonthlySummary? = null,
    val analysis: Analysis? = null,
    val aiConsentGranted: Boolean = false,
    val showSuggestions: Boolean = false,
    val selectedObservation: Int = 0,
    val isGenerating: Boolean = false,
    val error: AppError? = null,
) {
    val canGenerate: Boolean get() = aiConsentGranted && !isGenerating && summary?.hasData == true

    val observationsCount: Int get() = analysis?.observations?.size ?: 0
}

/**
 * Analysis state (FR-34…FR-41): the screen shows the disclosure before anything is requested, the
 * stored analysis for the month's current revision, and a fallback that keeps the deterministic
 * summary readable when the provider cannot deliver (FR-37).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalysisViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessions: SessionRepository,
    private val analyses: AnalysisRepository,
    private val consents: ConsentRepository,
    private val computeSummary: ComputeMonthlySummaryUseCase,
    private val requestAnalysis: RequestAnalysisUseCase,
    private val resolveInitialMonth: ResolveInitialMonthUseCase,
    private val serverAnalysis: ServerAnalysisRepository,
    private val serverFinance: ServerFinanceRepository,
    private val clock: ClockProvider = SystemClockProvider(),
    private val activeBank: ActiveBankStore = ActiveBankStore(),
) : ViewModel() {

    val usesServerAnalysis: Boolean get() = serverAnalysis.isEnabled

    private val month = MutableStateFlow<JakartaMonth?>(null)
    private val refreshTick = MutableStateFlow(0L)
    private val bankId = MutableStateFlow<String?>(null)
    private val banks = MutableStateFlow<List<BankOption>>(emptyList())
    private val banksRefreshTick = MutableStateFlow(0L)
    /** False until the active bank set (or its explicit absence) is known for this owner. */
    private val bankReady = MutableStateFlow(!serverFinance.isEnabled)
    private val ui = MutableStateFlow(UiToggles())
    // A drill-down route must still obey the one-year wall: clamp instead of requesting an
    // out-of-window month the backend would reject.
    private val requestedMonth = savedStateHandle.get<String>("monthId")
        ?.let(JakartaMonth::parse)
        ?.let { window().clamp(it) }

    private data class UiToggles(
        val showSuggestions: Boolean = false,
        val selectedObservation: Int = 0,
        val isGenerating: Boolean = false,
        val error: AppError? = null,
    )

    private data class ScopeInput(
        val ownerId: String,
        val month: JakartaMonth,
        val bankId: String?,
        val ready: Boolean,
    )

    init {
        viewModelScope.launch {
            // A category correction changes the classified totals the analysis reads, so the same
            // owner+month invalidation that refreshes Overview also refreshes this page.
            FinanceRefreshBus.events.collect { event ->
                val owner = sessions.current()?.ownerId
                if (owner == event.ownerId && month.value?.id() == event.monthId) {
                    refreshTick.update { it + 1 }
                }
            }
        }
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId
            month.value = requestedMonth
                ?: ownerId?.let { window().clamp(resolveInitialMonth(it)) }
        }
        viewModelScope.launch {
            // Daftar/Pengaturan changed the bank set: refresh the chips and re-resolve the scope.
            BankChangeBus.events.collect { ownerId ->
                if (sessions.current()?.ownerId == ownerId) banksRefreshTick.update { it + 1 }
            }
        }
        viewModelScope.launch {
            combine(
                sessions.observe().filterNotNull(),
                banksRefreshTick,
            ) { session, _ -> session.ownerId }
                .collect { ownerId ->
                    if (!serverFinance.isEnabled) {
                        banks.value = emptyList()
                        bankId.value = null
                        bankReady.value = true
                        return@collect
                    }
                    // Do not request a summary before the scope is known: that would briefly show
                    // the all-bank aggregate and could be mistaken for the selected bank's report.
                    bankReady.value = false
                    when (val result = serverFinance.banks(ownerId)) {
                        is Outcome.Success -> {
                            banks.value = result.value
                            val ids = result.value.map { it.id }.toSet()
                            val stored = activeBank.current(ownerId)?.bankId
                            // Beranda/Transaksi own the shared scope. Only fall back to the first
                            // bank when that scope is absent or archived, never silently to all
                            // banks while active banks exist (FR-95).
                            val resolved = stored?.takeIf { it in ids }
                                ?: result.value.firstOrNull()?.id
                            bankId.value = resolved
                            if (resolved != null) {
                                activeBank.select(
                                    ownerId,
                                    resolved,
                                    result.value.firstOrNull { it.id == resolved }?.displayName,
                                )
                            }
                            bankReady.value = true
                        }
                        is Outcome.Failure -> {
                            // A failed bank list must not fake a scope. Keep the current selection
                            // and let summary/analysis surface the failure.
                            banks.value = emptyList()
                            bankReady.value = true
                        }
                    }
                }
        }
        viewModelScope.launch {
            // Follow a bank changed on Beranda/Transaksi without reloading the bank set.
            activeBank.selection.collect { selection ->
                val ownerId = sessions.current()?.ownerId ?: return@collect
                if (selection != null && selection.ownerId == ownerId &&
                    selection.bankId != bankId.value
                ) {
                    bankId.value = selection.bankId
                }
            }
        }
    }

    val state: StateFlow<AnalysisUiState> = combine(
        sessions.observe().filterNotNull(),
        combine(
            combine(month.filterNotNull(), refreshTick) { selected, _ -> selected },
            combine(bankId, bankReady) { bank, ready -> bank to ready },
        ) { selectedMonth, scope -> Triple(selectedMonth, scope.first, scope.second) },
    ) { session, scope ->
        ScopeInput(session.ownerId, scope.first, scope.second, scope.third)
    }
        .flatMapLatest { (ownerId, selectedMonth, selectedBankId, ready) ->
            // B-1: with a backend configured the canonical month summary and stored analysis come
            // from the server; the local Room pipeline (empty on a fresh server-mode install) must
            // not gate the screen or the generate button.
            when {
                !serverAnalysis.isEnabled -> localState(ownerId, selectedMonth)
                // Wait for the scope instead of taking a provisional all-bank snapshot.
                !ready -> flow { emit(AnalysisUiState(isLoading = true, month = selectedMonth)) }
                else -> serverState(ownerId, selectedMonth, selectedBankId)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalysisUiState())

    private fun localState(ownerId: String, selectedMonth: JakartaMonth): Flow<AnalysisUiState> =
        combine(
            analyses.observeLatest(ownerId, selectedMonth.id()),
            consents.observeLatest(ownerId, ConsentPurpose.AI_PROCESSING),
            ui,
        ) { analysis, consent, toggles ->
            Triple(analysis, consent?.isGranted == true, toggles)
        }.flatMapLatest { (analysis, granted, toggles) ->
            flow {
                val summary = computeSummary(ownerId, selectedMonth, persist = false)
                emit(
                    AnalysisUiState(
                        isLoading = false,
                        month = selectedMonth,
                        summary = summary,
                        analysis = analysis,
                        aiConsentGranted = granted,
                        showSuggestions = toggles.showSuggestions,
                        selectedObservation = toggles.selectedObservation,
                        isGenerating = toggles.isGenerating,
                        error = toggles.error,
                    ),
                )
            }
        }

    private fun serverState(
        ownerId: String,
        selectedMonth: JakartaMonth,
        selectedBankId: String?,
    ): Flow<AnalysisUiState> = combine(
        consents.observeLatest(ownerId, ConsentPurpose.AI_PROCESSING),
        ui,
        banks,
    ) { consent, toggles, bankList ->
        Triple(consent?.isGranted == true, toggles, bankList)
    }.flatMapLatest { (granted, toggles, bankList) ->
        flow {
            // One scope for the summary, the stored report and the generation request. A selected
            // bank is always forwarded; a null id is only the explicit all-banks legacy scope.
            val summaryOutcome = serverFinance.summary(ownerId, selectedMonth, selectedBankId)
            val analysisOutcome = serverAnalysis.latest(ownerId, selectedMonth, selectedBankId)
            val summary = (summaryOutcome as? Outcome.Success)?.value
            val resolvedBank = bankList.firstOrNull { it.id == selectedBankId }
            emit(
                AnalysisUiState(
                    isLoading = false,
                    month = selectedMonth,
                    banks = bankList,
                    bankId = selectedBankId,
                    bankName = resolvedBank?.displayName,
                    summary = summary,
                    analysis = (analysisOutcome as? Outcome.Success)?.value
                        ?.toAnalysis(ownerId, selectedMonth),
                    aiConsentGranted = granted,
                    showSuggestions = toggles.showSuggestions,
                    selectedObservation = toggles.selectedObservation,
                    isGenerating = toggles.isGenerating,
                    error = (summaryOutcome as? Outcome.Failure)?.error
                        ?: (analysisOutcome as? Outcome.Failure)?.error
                        ?: toggles.error,
                ),
            )
        }
    }

    /** The rolling one-year window the arrows are bounded by (DRAFT-RET-01/02). */
    fun window(): RetentionWindow = RetentionWindow.of(clock)

    fun previousMonth() = month.update { current ->
        current?.takeIf(window()::canGoEarlier)?.previous() ?: current
    }

    fun nextMonth() = month.update { current ->
        current?.takeIf(window()::canGoLater)?.next() ?: current
    }

    fun showObservations() = ui.update { it.copy(showSuggestions = false) }

    fun showSuggestions() = ui.update { it.copy(showSuggestions = true) }

    fun selectObservation(index: Int) = ui.update { it.copy(selectedObservation = index) }

    /** Changes the analysis bank and publishes it to Beranda/Transaksi. */
    fun selectBank(id: String?) {
        bankId.value = id
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId ?: return@launch
            activeBank.select(
                ownerId,
                id,
                banks.value.firstOrNull { it.id == id }?.displayName,
            )
        }
    }

    fun generate(regenerate: Boolean = false) {
        val selectedMonth = month.value ?: return
        if (ui.value.isGenerating) return
        ui.update { it.copy(isGenerating = true, error = null) }
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId
            if (ownerId == null) {
                ui.update { it.copy(isGenerating = false) }
                return@launch
            }
            val result = if (serverAnalysis.isEnabled) {
                serverAnalysis.generate(ownerId, selectedMonth, bankId.value, regenerate)
            } else {
                requestAnalysis(ownerId, selectedMonth, regenerate)
            }
            ui.update {
                it.copy(
                    isGenerating = false,
                    error = (result as? Outcome.Failure)?.error,
                    selectedObservation = 0,
                )
            }
            if (result is Outcome.Success && serverAnalysis.isEnabled) {
                // The response itself carries the fresh snapshot; the next collection re-reads it.
                refreshTick.update { it + 1 }
            }
        }
    }
}

/**
 * B-1/B-2: the domain view of a server-stored analysis. The status is the effective status mapped
 * from the server's canonical freshness, so the revision comparison in `displayStatus` is only a
 * fallback and never overrides a dependency-hash STALE the backend already reported.
 */
private fun ServerAnalysis.toAnalysis(ownerId: String, month: JakartaMonth): Analysis = Analysis(
    id = "server:${month.id()}:$inputRevision",
    ownerId = ownerId,
    monthId = month.id(),
    summaryId = "server:${month.id()}:$inputRevision",
    inputRevision = inputRevision,
    consentId = null,
    providerId = "backend-go",
    modelId = "server",
    promptVersion = promptVersion,
    observations = observations,
    suggestions = suggestions,
    limitations = limitations,
    status = status,
    validation = ValidationOutcome.valid(regenerationCount = 0, at = createdAt),
    usage = null,
    createdAt = createdAt,
)
