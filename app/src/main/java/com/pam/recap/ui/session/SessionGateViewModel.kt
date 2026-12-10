package com.pam.recap.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.data.security.DeletionReceiptStore
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.repository.BackendSessionRepository
import com.pam.recap.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * FR-01/FR-81/FR-82 auth gate.
 *
 * `Loading` is the splash: the local session is read first, then `GET /v1/me` decides whether the
 * account still needs Daftar. The server is authoritative because a cached `needsOnboarding` flag
 * can be stale after completion on another install. A transport failure keeps the cached session
 * usable (the screens own their retry states); only a rejected session signs the owner out.
 *
 * Gmail is deliberately absent from this gate: it is optional and skippable (FR-74). New accounts
 * see it as the second Daftar step, existing accounts manage it from Pengaturan.
 */
sealed interface GateState {
    data object Loading : GateState

    data object NeedsSignIn : GateState

    /** A Google identity that still has to save its first bank (Daftar). */
    data class NeedsOnboarding(val session: Session) : GateState

    data class Ready(val session: Session) : GateState
}

@HiltViewModel
class SessionGateViewModel @Inject constructor(
    private val sessions: SessionRepository,
    private val backendSessions: BackendSessionRepository,
    /**
     * Owner provenance for the signed-out deletion receipt. Optional so the pure gate tests stay
     * free of Android storage; the app binds the Keystore-backed store.
     */
    private val deletionReceipts: DeletionReceiptStore? = null,
) : ViewModel() {

    private val _state = MutableStateFlow<GateState>(GateState.Loading)
    val state: StateFlow<GateState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sessions.observe().collect { session ->
                // Recorded before `resolve` can suspend on `GET /v1/me`: while a returning account
                // waits on the network the sign-in screen is still on top, and a CTA left over from
                // the previous owner must not be usable with the new account's device session.
                if (session != null) deletionReceipts?.markActiveOwner(session.ownerId)
                _state.value = resolve(session)
            }
        }
    }

    private suspend fun resolve(session: Session?): GateState {
        if (session == null) return GateState.NeedsSignIn
        if (!backendSessions.isEnabled) {
            return if (session.needsOnboarding) {
                GateState.NeedsOnboarding(session)
            } else {
                GateState.Ready(session)
            }
        }
        return when (val profile = backendSessions.me(session.ownerId)) {
            is Outcome.Success -> {
                val remote = profile.value
                // Reconcile the cache without re-triggering a write on every emission.
                if (remote.googleLinked != session.googleLinked) {
                    sessions.setGoogleLinked(session.ownerId, remote.googleLinked)
                }
                if (remote.requiresOnboarding != session.needsOnboarding) {
                    sessions.setNeedsOnboarding(session.ownerId, remote.requiresOnboarding)
                }
                if (remote.requiresOnboarding) {
                    GateState.NeedsOnboarding(session.copy(needsOnboarding = true))
                } else {
                    GateState.Ready(session.copy(needsOnboarding = false))
                }
            }

            is Outcome.Failure -> when (profile.error) {
                is AppError.Unauthorized -> {
                    // The refresh family is dead; end the local shell so Back cannot restore it.
                    backendSessions.expire()
                    GateState.NeedsSignIn
                }
                // Offline or backend hiccup: trust the cached flag and let each screen retry.
                else -> if (session.needsOnboarding) {
                    GateState.NeedsOnboarding(session)
                } else {
                    GateState.Ready(session)
                }
            }
        }
    }
}
