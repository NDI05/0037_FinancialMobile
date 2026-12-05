package com.pam.recap.ui.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.GoogleSignInResult
import com.pam.recap.domain.repository.AccountRepository
import com.pam.recap.domain.repository.GoogleSignInGateway
import com.pam.recap.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountUiState(
    val isBackendEnabled: Boolean = true,
    // --- Google link state for the signed-in account editor ---
    /** `PAM_GOOGLE_SSO_ENABLED`: false keeps every Google entry point hidden. */
    val googleSsoEnabled: Boolean = false,
    val googleBusy: Boolean = false,
    val googleLinked: Boolean = false,
    /** Set after `POST /v1/auth/google/link` succeeds; the card switches to "linked". */
    val googleLinkNotice: Boolean = false,
    val googleLinkError: AppError? = null,
    val isSignedIn: Boolean = false,
    val signedInLabel: String? = null,
) {

    /** The link card only exists for a signed-in account on a build with Google configured. */
    val showGoogleLinkCard: Boolean
        get() = googleSsoEnabled && isBackendEnabled && isSignedIn && !googleLinked
}

/**
 * Signed-in "Akun" editor reached from Pengaturan.
 *
 * Sign-in and registration live exclusively in [com.pam.recap.ui.feature.auth.AuthScreen]; this
 * screen never renders an email/password form (FR-51 retired PAM passwords). It only shows the
 * linked identity and lets the owner attach Google or open the Gmail editor.
 */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val accounts: AccountRepository,
    private val sessions: SessionRepository,
    private val googleSignIn: GoogleSignInGateway,
) : ViewModel() {

    private val _state = MutableStateFlow(
        AccountUiState(
            isBackendEnabled = accounts.isBackendEnabled,
            googleSsoEnabled = accounts.isGoogleSsoEnabled && googleSignIn.isAvailable,
        ),
    )
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sessions.observe().collect { session ->
                _state.update {
                    it.copy(
                        isSignedIn = session != null,
                        signedInLabel = session?.mailboxLabel ?: session?.displayName,
                        googleLinked = session?.googleLinked ?: it.googleLinked,
                    )
                }
                // The session store is the offline truth; `/v1/me` is the fresh one. A failure keeps
                // the cached value instead of turning the account screen into an error page.
                val ownerId = session?.ownerId ?: return@collect
                if (!_state.value.googleSsoEnabled) return@collect
                when (val remote = accounts.googleLinked(ownerId)) {
                    is Outcome.Success -> {
                        sessions.setGoogleLinked(ownerId, remote.value)
                        _state.update { it.copy(googleLinked = remote.value) }
                    }

                    is Outcome.Failure -> {
                        // A rejected bearer is a dead session, not a link failure the owner can
                        // retry forever; the gate replaces this screen with Google sign-in.
                        if (remote.error is AppError.Unauthorized) {
                            runCatching { sessions.signOut() }
                        }
                    }
                }
            }
        }
    }

    fun clearGoogleLinkError() = _state.update { it.copy(googleLinkError = null) }

    fun clearGoogleLinkNotice() = _state.update { it.copy(googleLinkNotice = false) }

    /**
     * `POST /v1/auth/google/link` for the signed-in owner; a 409 keeps the session untouched.
     * The nonce comes from the backend and the ID token from Credential Manager. A cancelled
     * Google sheet leaves the screen idle, not in an error state (FR-72).
     */
    fun linkGoogle() {
        val snapshot = _state.value
        if (!snapshot.showGoogleLinkCard || snapshot.googleBusy) return
        _state.update { it.copy(googleBusy = true, googleLinkError = null, googleLinkNotice = false) }
        viewModelScope.launch {
            val nonce = when (val result = accounts.googleNonce()) {
                is Outcome.Failure -> {
                    _state.update { it.copy(googleBusy = false, googleLinkError = result.error) }
                    return@launch
                }
                is Outcome.Success -> result.value.nonce
            }
            when (val credential = googleSignIn.requestIdToken(nonce)) {
                is GoogleSignInResult.Cancelled ->
                    _state.update { it.copy(googleBusy = false) }

                is GoogleSignInResult.Failure ->
                    _state.update { it.copy(googleBusy = false, googleLinkError = credential.error) }

                is GoogleSignInResult.Success -> {
                    when (val result = accounts.googleLink(credential.token.value, nonce)) {
                        is Outcome.Failure -> {
                            // A 401 on the link means the PAM session behind it is gone; keeping
                            // the editor would only offer a retry that can never succeed.
                            if (result.error is AppError.Unauthorized) {
                                runCatching { sessions.signOut() }
                            }
                            _state.update {
                                it.copy(googleBusy = false, googleLinkError = result.error)
                            }
                        }

                        is Outcome.Success -> _state.update {
                            it.copy(googleBusy = false, googleLinked = true, googleLinkNotice = true)
                        }
                    }
                }
            }
        }
    }
}
