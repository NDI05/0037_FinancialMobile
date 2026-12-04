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
)
