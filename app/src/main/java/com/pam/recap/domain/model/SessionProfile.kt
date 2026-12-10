package com.pam.recap.domain.model

/**
 * `GET /v1/me` projection used by the splash session check (FR-01/FR-81/FR-82).
 *
 * The server is the authority on whether the account still needs Daftar: a locally cached
 * [Session.needsOnboarding] flag can be stale after a completion on another install, so the gate
 * reconciles it against [registrationRequired] on every cold start.
 */
data class SessionProfile(
    val sessionScope: String?,
    val registrationRequired: Boolean,
    val googleLinked: Boolean,
    val bankCount: Int,
    val deletionInProgress: Boolean,
) {
    /**
     * The contract sends `registrationRequired` and `sessionScope` together, but one field can be
     * missing on an older deployment or a partial response. Either signal is enough to keep an
     * identity on Daftar; a missing pair must never silently unlock the full-scope screens.
     */
    val requiresOnboarding: Boolean
        get() = registrationRequired || sessionScope.equals(SCOPE_ONBOARDING, ignoreCase = true)

    private companion object {
        const val SCOPE_ONBOARDING = "onboarding"
    }
}
