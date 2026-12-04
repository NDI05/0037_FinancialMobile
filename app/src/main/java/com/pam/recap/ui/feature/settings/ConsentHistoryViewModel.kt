package com.pam.recap.ui.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.Consent
import com.pam.recap.domain.model.ConsentPurpose
import com.pam.recap.domain.model.DeletionRequest
import com.pam.recap.domain.model.DeletionResult
import com.pam.recap.domain.model.GoogleSignInResult
import com.pam.recap.domain.repository.AccountRepository
import com.pam.recap.domain.repository.ConsentRepository
import com.pam.recap.domain.repository.DeletionRepository
import com.pam.recap.domain.repository.GoogleSignInGateway
import com.pam.recap.domain.repository.SessionRepository
import com.pam.recap.domain.usecase.RequestDeletionUseCase
import com.pam.recap.domain.usecase.WithdrawAiConsentUseCase
import com.pam.recap.domain.model.NoticeVersion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Instant

/** FR-03/FR-49 consent ledger history. */
data class ConsentHistoryUiState(
    val isLoading: Boolean = true,
    val entries: List<Consent> = emptyList(),
)

/** FR-49: the append-only ledger, newest first, with purpose, notice version and decision. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ConsentHistoryViewModel @Inject constructor(
    sessions: SessionRepository,
    consents: ConsentRepository,
) : ViewModel() {

    val state: StateFlow<ConsentHistoryUiState> = sessions.observe()
        .filterNotNull()
        .flatMapLatest { session ->
            consents.observeLedger(session.ownerId).let { ledger ->
                combine(ledger, flowOf(Unit)) { entries, _ ->
                    ConsentHistoryUiState(isLoading = false, entries = entries)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConsentHistoryUiState())
}

/** R-08 deletion flow: explain → type HAPUS + re-authenticate → accepted → receipt status. */
data class DataDeletionUiState(
    val step: DeletionStep = DeletionStep.Explanation,
    val isBusy: Boolean = false,
    /** The literal gate: the destructive button only unlocks on this exact word. */
    val confirmationInput: String = "",
    val serverPassword: String = "",
    /** True when this build can prove identity with Google instead of the legacy password. */
    val reauthWithGoogle: Boolean = false,
    val request: DeletionRequest? = null,
    /** SLA the backend acknowledged (contract §4.3); null when the app runs offline. */
    val serverSlaDays: Int? = null,
    val serverState: String? = null,
    /** Bearer receipt for the public status screen; null for device-only cleanup. */
    val receipt: String? = null,
    val deviceOnly: Boolean = false,
    val error: Int? = null,
) {
    val confirmationMatches: Boolean get() = confirmationInput.trim() == CONFIRMATION_WORD

    companion object {
        const val CONFIRMATION_WORD = "HAPUS"
    }
}

enum class DeletionStep {
    Explanation,
    Confirm,
    Done,
}

/**
 * FR-47/FR-48 + R-08: deletion requires the typed word HAPUS and a fresh re-authentication. A
 * Google-linked account proves itself with a new nonce + Credential Manager ID token; the account
 * password is only the legacy fallback when SSO is not configured. A 202 keeps the receipt so the
 * separate Status Penghapusan screen can be read after the session is revoked.
 */
@HiltViewModel
class DataDeletionViewModel @Inject constructor(
    private val sessions: SessionRepository,
    private val deletion: DeletionRepository,
    private val requestDeletion: RequestDeletionUseCase,
    private val withdrawAiConsent: WithdrawAiConsentUseCase,
    private val accounts: AccountRepository,
    private val googleSignIn: GoogleSignInGateway,
) : ViewModel() {

    private val _state = MutableStateFlow(
        DataDeletionUiState(
            // The Google path is the product default; the password field only appears when this
            // build has no SSO client or Credential Manager is unavailable.
            reauthWithGoogle = accounts.isGoogleSsoEnabled && googleSignIn.isAvailable,
        ),
    )
    val state: StateFlow<DataDeletionUiState> = _state

    fun continueToConfirm() {
        _state.update { it.copy(step = DeletionStep.Confirm, error = null) }
    }

    fun clearSensitive() {
        _state.update { it.copy(serverPassword = "", confirmationInput = "") }
    }

    fun onConfirmationChange(value: String) {
        _state.update { it.copy(confirmationInput = value, error = null) }
    }

    fun onServerPasswordChange(value: String) {
        _state.update { it.copy(serverPassword = value) }
    }

    fun confirmDeletion() {
        val current = _state.value
        if (current.isBusy) return
        if (!current.confirmationMatches) {
            _state.update { it.copy(error = com.pam.recap.R.string.deletion_confirmation_required) }
            return
        }
        if (!current.reauthWithGoogle && current.serverPassword.isBlank()) {
            _state.update { it.copy(error = com.pam.recap.R.string.deletion_password_required) }
            return
        }
        _state.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId
            if (ownerId == null) {
                _state.update { it.copy(isBusy = false, error = com.pam.recap.R.string.error_not_signed_in) }
                return@launch
            }
            val active = deletion.active(ownerId)
            if (active != null) {
                _state.update { it.copy(isBusy = false, error = com.pam.recap.R.string.error_deletion_in_progress) }
                return@launch
            }
            if (current.reauthWithGoogle) {
                when (val reauth = reauthenticateWithGoogle()) {
                    is Outcome.Failure -> {
                        _state.update { it.copy(isBusy = false, error = com.pam.recap.ui.util.appErrorRes(reauth.error)) }
                        return@launch
                    }
                    is Outcome.Success -> submit(ownerId, reauth.value)
                }
            } else {
                submit(ownerId, GoogleProof.None)
            }
        }
    }

    private suspend fun reauthenticateWithGoogle(): Outcome<GoogleProof> {
        val nonce = when (val result = accounts.googleNonce()) {
            is Outcome.Failure -> return result
            is Outcome.Success -> result.value.nonce
        }
        return when (val credential = googleSignIn.requestIdToken(nonce)) {
            is GoogleSignInResult.Cancelled -> Outcome.Failure(
                com.pam.recap.core.result.AppError.Validation(com.pam.recap.core.result.AppErrorRules.REAUTH_REQUIRED),
            )
            is GoogleSignInResult.Failure -> Outcome.Failure(credential.error)
            is GoogleSignInResult.Success -> Outcome.Success(
                GoogleProof(googleIdToken = credential.token.value, googleNonce = nonce),
            )
        }
    }

    private suspend fun submit(ownerId: String, proof: GoogleProof) {
        val password = _state.value.serverPassword
        val result = requestDeletion(
            ownerId = ownerId,
            reauthenticatedAt = Instant.fromEpochMilliseconds(System.currentTimeMillis()),
            serverPassword = password.takeIf { it.isNotBlank() },
            googleIdToken = proof.googleIdToken,
            googleNonce = proof.googleNonce,
        )
        when (result) {
            is Outcome.Failure -> _state.update {
                it.copy(
                    isBusy = false,
                    serverPassword = "",
                    error = com.pam.recap.ui.util.appErrorRes(result.error),
                )
            }

            is Outcome.Success -> _state.update {
                it.copy(
                    step = DeletionStep.Done,
                    isBusy = false,
                    serverPassword = "",
                    confirmationInput = "",
                    request = result.value.request,
                    serverSlaDays = result.value.serverSlaDays,
                    serverState = result.value.serverState,
                    receipt = result.value.serverReceipt,
                    deviceOnly = result.value.deviceOnly,
                )
            }
        }
    }

    private data class GoogleProof(
        val googleIdToken: String? = null,
        val googleNonce: String? = null,
    ) {
        companion object {
            val None = GoogleProof()
        }
    }

    /** Offered from the ledger so the user can withdraw AI processing explicitly (FR-04). */
    fun withdrawAiConsent() {
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId ?: return@launch
            withdrawAiConsent(ownerId, NoticeVersion.CURRENT)
        }
    }
}
