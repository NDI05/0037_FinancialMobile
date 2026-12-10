package com.pam.recap.ui.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.data.security.DeletionReceiptStore
import com.pam.recap.domain.model.GoogleSignInResult
import com.pam.recap.domain.repository.AccountRepository
import com.pam.recap.domain.repository.GoogleSignInGateway
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** FR-81/FR-82: the two entry tabs share one Google button; the server decides the outcome. */
enum class AuthTab {
    DAFTAR,
    MASUK,
}

data class AuthUiState(
    val tab: AuthTab = AuthTab.MASUK,
    val busy: Boolean = false,
    val error: AppError? = null,
    /** False when the backend is absent, the build has no Web client ID, or Credential Manager is unavailable. */
    val googleAvailable: Boolean = false,
    /**
     * R-08: a deletion receipt from the account that last used this install is readable without a
     * session, so the sign-in screen may offer the read-only status surface. The token itself stays
     * in [DeletionReceiptStore] and never enters the route.
     */
    val hasSignedOutDeletionStatus: Boolean = false,
)

/**
 * Google-only entry (FR-51 discontinued password access).
 *
 * The tab is copy, not routing: a brand-new Google identity gets an onboarding session and the gate
 * sends it to Daftar, while a completed identity gets a full session and lands on Ringkasan. The
 * nonce is requested before every Credential Manager call (FR-72) and a cancelled sheet is idle,
 * not an error.
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val accounts: AccountRepository,
    private val googleSignIn: GoogleSignInGateway,
    /** Optional so legacy tests keep compiling; the app binds the Keystore-backed store. */
    private val receipts: DeletionReceiptStore? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(
        AuthUiState(
            googleAvailable = accounts.isBackendEnabled &&
                accounts.isGoogleSsoEnabled &&
                googleSignIn.isAvailable,
        ),
    )
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        refreshSignedOutDeletionStatus()
    }

    /**
     * The signed-out entry is offered only for a receipt whose owner is still the account that
     * last used this device; a receipt whose provenance is missing or belongs to another account
     * stays hidden instead of exposing another account's status.
     */
    private fun refreshSignedOutDeletionStatus() {
        viewModelScope.launch {
            val eligible = runCatching { receipts?.readSignedOut() != null }.getOrDefault(false)
            _state.update { it.copy(hasSignedOutDeletionStatus = eligible) }
        }
    }

    fun selectTab(tab: AuthTab) {
        _state.update { it.copy(tab = tab, error = null) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun continueWithGoogle() {
        val snapshot = _state.value
        if (!snapshot.googleAvailable || snapshot.busy) return
        // A sign-in attempt can change the device's account. Withdraw the previous owner's status
        // shortcut until the attempt is known to have failed, so a race before the gate records the
        // new owner cannot leave it tappable for the incoming account.
        _state.update {
            it.copy(busy = true, error = null, hasSignedOutDeletionStatus = false)
        }
        viewModelScope.launch {
            val nonce = when (val result = accounts.googleNonce()) {
                is Outcome.Failure -> {
                    _state.update { it.copy(busy = false, error = result.error) }
                    refreshSignedOutDeletionStatus()
                    return@launch
                }
                is Outcome.Success -> result.value.nonce
            }
            when (val credential = googleSignIn.requestIdToken(nonce)) {
                is GoogleSignInResult.Cancelled -> {
                    _state.update { it.copy(busy = false) }
                    refreshSignedOutDeletionStatus()
                }

                is GoogleSignInResult.Failure -> {
                    _state.update { it.copy(busy = false, error = credential.error) }
                    refreshSignedOutDeletionStatus()
                }

                is GoogleSignInResult.Success -> {
                    when (val result = accounts.googleSignIn(credential.token.value, nonce)) {
                        is Outcome.Failure -> {
                            _state.update { it.copy(busy = false, error = result.error) }
                            refreshSignedOutDeletionStatus()
                        }
                        // The session store changes; SessionGateViewModel moves the graph. The
                        // shortcut stays withdrawn so the previous owner's receipt cannot be
                        // reopened while the gate records the newly signed-in account.
                        is Outcome.Success -> _state.update {
                            it.copy(busy = false, error = null)
                        }
                    }
                }
            }
        }
    }
}
