package com.pam.recap.ui.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.OnboardingRepository
import com.pam.recap.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Daftar onboarding state: the reviewed catalog plus the selected catalog ids. */
data class OnboardingUiState(
    val loading: Boolean = true,
    val banks: List<BankOption> = emptyList(),
    val selected: Set<String> = emptySet(),
    val submitting: Boolean = false,
    val error: AppError? = null,
    val completed: Boolean = false,
) {
    val canSubmit: Boolean get() = !submitting && selected.isNotEmpty()
}

/**
 * Finance Mobile v0.3 Daftar: a Google-provisioned account must save at least one bank before the
 * full-scope token is minted. The screen never creates a local profile; completion is server-side
 * and the gate clears only after the token swap succeeded.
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

    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return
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
            when (val result = onboarding.complete(ownerId, current.selected.toList())) {
                is Outcome.Success -> _state.update { it.copy(submitting = false, completed = true) }
                is Outcome.Failure -> _state.update {
                    it.copy(submitting = false, error = result.error)
                }
            }
        }
    }
}
