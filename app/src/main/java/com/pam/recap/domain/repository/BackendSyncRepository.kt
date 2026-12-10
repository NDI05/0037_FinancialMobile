package com.pam.recap.domain.repository

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.result.map
import com.pam.recap.domain.model.ConsentDecision
import com.pam.recap.domain.model.ConsentPurpose

/**
 * Server-side copies of the local state the analysis gate depends on (contract §4).
 *
 * All of these are no-ops when no backend is configured, and none of them may fail a local
 * decision: the device remains the source of truth for the UI (offline-first, NFR-03).
 */
interface BackendConsentSync {
    /** True when a v0.4 server is configured. */
    val isEnabled: Boolean get() = false

    /**
     * Fire-and-forget legacy path. The v0.4 gate uses [recordConfirmed], which reports whether the
     * server ledger acknowledged the decision.
     */
    suspend fun record(
        ownerId: String,
        purpose: ConsentPurpose,
        decision: ConsentDecision,
        noticeVersion: String,
    )

    suspend fun recordConfirmed(
        ownerId: String,
        purpose: ConsentPurpose,
        decision: ConsentDecision,
        noticeVersion: String,
    ): Outcome<Unit> = runCatching {
        record(ownerId, purpose, decision, noticeVersion)
    }.fold({ Outcome.Success(Unit) }, { Outcome.Failure(AppError.Network("consent_push_failed")) })
}

/** FR-33: pushes the aggregate + revision so the server freezes the same input it will analyse. */
interface BackendSummarySync {
    suspend fun push(request: AnalysisRequest): Outcome<Unit>
}

/** FR-47/FR-48: creates the server-side deletion request and reads its public receipt. */
interface BackendDeletionSync {
    /** True when a v0.4 server is configured; local-only deletion is a different action. */
    val isEnabled: Boolean get() = false

    /** Legacy/no-reauth fallback used by older callers and offline doubles. */
    suspend fun request(ownerId: String): Outcome<Int>

    /**
     * Server-side deletion requires a recent re-authentication and the literal confirmation.
     * R-08: a Google-linked account proves itself with a fresh ID token + nonce; the password is
     * only the legacy fallback for accounts without Google (and for builds without SSO).
     * Implementations that do not support it fall back to [request] so doubles stay compatible.
     */
    suspend fun request(
        ownerId: String,
        password: String,
        confirmation: String = "DELETE_WORKSPACE",
        googleIdToken: String? = null,
        googleNonce: String? = null,
    ): Outcome<BackendDeletionAck> = request(ownerId).map {
        BackendDeletionAck("", "UNKNOWN", it, null)
    }

    /**
     * `GET /v1/deletion-receipts/{token}` is public on purpose: the session is revoked when the
     * request is accepted, so the receipt is the only way to check progress afterwards (R-08).
     */
    suspend fun status(receipt: String): Outcome<BackendDeletionStatus> =
        Outcome.Failure(AppError.Configuration("backend_not_configured"))
}

data class BackendDeletionAck(
    val id: String,
    val state: String,
    val slaDays: Int,
    val receiptToken: String?,
)

/**
 * `PENDING` → still processing, `COMPLETED` → every active row is gone, `CANCELLED` → the owner
 * withdrew the request before the sweep ran and the account stays active.
 */
data class BackendDeletionStatus(
    val state: String,
    val requestedAt: String? = null,
    val completedAt: String? = null,
    val slaDays: Int = 7,
)
