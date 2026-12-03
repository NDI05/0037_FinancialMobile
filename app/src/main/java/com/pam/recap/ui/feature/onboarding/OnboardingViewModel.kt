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
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Daftar onboarding state: the reviewed catalog plus catalog/custom bank selections. */
data class OnboardingUiState(
    val loading: Boolean = true,
    val banks: List<BankOption> = emptyList(),
    val selected: Set<String> = emptySet(),
    val query: String = "",
    val customName: String = "",
    val showCustomName: Boolean = false,
    val submitting: Boolean = false,
    val error: AppError? = null,
    val completed: Boolean = false,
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
 * full-scope token is minted. Catalog banks and one "Bank Lain" custom name both reach the same
 * `POST /v1/onboarding/complete` contract; a failure leaves the owner on this screen (FR-83/84).
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val sessions: SessionRepository,
    private val onboarding: OnboardingRepository,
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
                is Outcome.Failure -> _state.update {
                    it.copy(loading = false, error = result.error)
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

    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return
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
            when (val result = onboarding.complete(ownerId, selections)) {
                is Outcome.Success -> _state.update { it.copy(submitting = false, completed = true) }
                is Outcome.Failure -> _state.update {
                    // Stay on Daftar: the session is still the restricted onboarding token.
                    it.copy(submitting = false, error = result.error)
                }
            }
        }
    }
}
