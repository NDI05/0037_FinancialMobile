package com.pam.recap.ui.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.BankSelection
import com.pam.recap.domain.repository.OnboardingRepository
import com.pam.recap.domain.repository.SessionRepository
import com.pam.recap.domain.model.ConsentDecision
import com.pam.recap.domain.model.ConsentPurpose
import com.pam.recap.domain.model.NoticeVersion
import com.pam.recap.domain.usecase.RecordConsentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Daftar is two steps: the mandatory bank choice, then the optional Gmail offer (FR-74/FR-83). */
enum class OnboardingStep {
    BANKS,
    GMAIL,
}

/** Daftar onboarding state: the reviewed catalog plus catalog/custom bank selections. */
data class OnboardingUiState(
    val loading: Boolean = true,
    val banks: List<BankOption> = emptyList(),
    val selected: Set<String> = emptySet(),
    val query: String = "",
    val customName: String = "",
    val showCustomName: Boolean = false,
    val step: OnboardingStep = OnboardingStep.BANKS,
    val submitting: Boolean = false,
    val error: AppError? = null,
    val completed: Boolean = false,
    /** True when the user chose Hubungkan Gmail; the host opens the OAuth screen. */
    val completedWithConnect: Boolean = false,
) {
    /** FR-84: one client-side search over the reviewed snapshot's names and aliases. */
    val filteredBanks: List<BankOption>
        get() {
            val needle = query.trim()
            if (needle.isEmpty()) return banks
            return banks.filter { bank ->
                bank.displayName.contains(needle, ignoreCase = true) ||
                    bank.aliases.any { it.contains(needle, ignoreCase = true) }
            }
        }

    val trimmedCustomName: String get() = customName.trim()

    val customNameError: Boolean
        get() = customName.isNotEmpty() &&
            (trimmedCustomName.isEmpty() || trimmedCustomName.length > MAX_CUSTOM_BANK_NAME)

    val canSubmit: Boolean
        get() = !submitting && !customNameError &&
            (selected.isNotEmpty() || trimmedCustomName.isNotEmpty())

    companion object {
        const val MAX_CUSTOM_BANK_NAME = 80
    }
}

/**
 * Finance Mobile v0.3 Daftar: a Google-provisioned account must save at least one bank before the
 * full-scope token is minted. The Gmail choice is collected on step 2 and sent as the contract's
 * `gmailChoice` UI hint; it never records consent by itself (FR-03). A failure leaves the owner on
 * the current step so nothing is claimed as saved (FR-83/FR-84).
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val sessions: SessionRepository,
    private val onboarding: OnboardingRepository,
    private val recordConsent: RecordConsentUseCase? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId
            if (ownerId == null) {
                _state.update {
                    it.copy(loading = false, error = AppError.Validation(AppErrorRules.NOT_SIGNED_IN))
                }
                return@launch
            }
            when (val result = onboarding.catalog(ownerId)) {
                is Outcome.Success -> _state.update {
                    it.copy(loading = false, banks = result.value, error = null)
                }
                is Outcome.Failure -> {
                    // A rejected session cannot be repaired by retrying the catalog: drop the dead
                    // shell and let the gate return to Google sign-in. Other failures stay on the
                    // screen with the retry action.
                    if (result.error is AppError.Unauthorized) runCatching { sessions.signOut() }
                    _state.update { it.copy(loading = false, error = result.error) }
                }
            }
        }
    }

    fun setQuery(value: String) {
        _state.update { it.copy(query = value) }
    }

    fun toggle(bankId: String) {
        _state.update { current ->
            val next = if (bankId in current.selected) {
                current.selected - bankId
            } else {
                current.selected + bankId
            }
            current.copy(selected = next, error = null)
        }
    }

    fun showCustomName() {
        _state.update { it.copy(showCustomName = true) }
    }

    fun hideCustomName() {
        _state.update { it.copy(showCustomName = false, customName = "") }
    }

    fun setCustomName(value: String) {
        _state.update { it.copy(customName = value, error = null) }
    }

    /** Step 1 CTA: keep the selection in memory and show the optional Gmail offer. */
    fun continueToGmail() {
        val current = _state.value
        if (!current.canSubmit || current.step != OnboardingStep.BANKS) return
        _state.update { it.copy(step = OnboardingStep.GMAIL, error = null) }
    }

    fun backToBanks() {
        if (_state.value.submitting) return
        _state.update { it.copy(step = OnboardingStep.BANKS, error = null) }
    }

    /**
     * Step 2: commit the banks and the Gmail hint in one `/v1/onboarding/complete` call. The local
     * Daftar flag is cleared by the repository only after the server commit and token upgrade.
     */
    fun chooseGmail(connect: Boolean) {
        val current = _state.value
        if (!current.canSubmit || current.submitting) return
        val selections = buildList {
            current.selected.forEach { add(BankSelection.Catalog(it)) }
            if (current.trimmedCustomName.isNotEmpty()) {
                add(BankSelection.Custom(current.trimmedCustomName))
            }
        }
        if (selections.isEmpty()) return
        _state.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId
            if (ownerId == null) {
                _state.update {
                    it.copy(
                        submitting = false,
                        error = AppError.Validation(AppErrorRules.NOT_SIGNED_IN),
                    )
                }
                return@launch
            }
            when (val result = onboarding.complete(
                ownerId = ownerId,
                selections = selections,
                gmailChoice = if (connect) "CONNECT" else "SKIP",
            )) {
                is Outcome.Success -> {
                    if (!connect) {
                        runCatching { sessions.skipGmailOnboarding(ownerId) }
                        // FR-03: a skip is a decision too. The bank commit already succeeded, so a
                        // failed acknowledgement must not strand the owner after a completed
                        // onboarding; Settings can still show the ledger and retry.
                        runCatching {
                            recordConsent?.invoke(
                                ownerId = ownerId,
                                purpose = ConsentPurpose.GMAIL_READ,
                                noticeVersion = NoticeVersion.CURRENT,
                                decision = ConsentDecision.DECLINED,
                            )
                        }
                    }
                    _state.update {
                        it.copy(
                            submitting = false,
                            completed = true,
                            completedWithConnect = connect,
                        )
                    }
                }
                is Outcome.Failure -> {
                    // 401 after the server may already have committed (for example a lost
                    // response) means the onboarding token is stale. Keeping the shell would make
                    // "coba lagi" loop forever, so end the dead session and let Google sign-in
                    // return to the completed account.
                    if (result.error is AppError.Unauthorized) runCatching { sessions.signOut() }
                    _state.update { it.copy(submitting = false, error = result.error) }
                }
            }
        }
    }
}
