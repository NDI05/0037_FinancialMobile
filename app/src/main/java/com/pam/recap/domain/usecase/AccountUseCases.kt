package com.pam.recap.domain.usecase

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.security.OwnerIdFactory
import com.pam.recap.core.time.ClockProvider
import com.pam.recap.core.util.IdGenerator
import com.pam.recap.data.push.PushRegistrationCoordinator
import com.pam.recap.data.security.DeletionReceiptStore
import com.pam.recap.domain.model.ConsentPurpose
import com.pam.recap.domain.model.DeletionRequest
import com.pam.recap.domain.model.DeletionResult
import com.pam.recap.domain.model.DeletionState
import com.pam.recap.domain.model.GmailConnection
import com.pam.recap.domain.model.GmailConnectionState
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.repository.AnalysisRepository
import com.pam.recap.domain.repository.AutoCategoryScheduler
import com.pam.recap.domain.repository.AutoSyncScheduler
import com.pam.recap.domain.repository.SyncCursorStore
import com.pam.recap.domain.repository.BackendDeletionAck
import com.pam.recap.domain.repository.BackendDeletionSync
import com.pam.recap.domain.repository.AppPasswordVault
import com.pam.recap.data.security.ImportUploadJournal
import com.pam.recap.domain.repository.BackendSessionRepository
import com.pam.recap.domain.repository.ConsentRepository
import com.pam.recap.domain.repository.DeletionRepository
import com.pam.recap.domain.repository.DemoDataPort
import com.pam.recap.domain.repository.GmailConnectionRepository
import com.pam.recap.domain.repository.GmailMailboxLabelProvider
import com.pam.recap.domain.repository.GmailSource
import com.pam.recap.domain.repository.ImportRepository
import com.pam.recap.domain.repository.SessionRepository
import com.pam.recap.domain.repository.SummaryRepository
import com.pam.recap.domain.repository.TransactionRepository
import javax.inject.Inject
import kotlin.time.Instant

/**
 * FR-01/FR-02 sign-in. The account id is hashed into an opaque owner id so the encrypted database
 * never stores the raw mailbox address (only the single `mailboxLabel` the settings screen shows).
 *
 * OI-01: when the app runs in demo mode the signed-in session seeds the February-2026 dataset
 * once (A9), through the [DemoDataPort] instead of touching the data layer directly.
 */
class SignInUseCase @Inject constructor(
    private val sessions: SessionRepository,
    private val demoData: DemoDataPort,
    private val clock: ClockProvider,
    private val autoSync: AutoSyncScheduler? = null,
    private val autoCategory: AutoCategoryScheduler? = null,
) {

    /**
     * [isDemo] is a *display* label only ("this session runs on the offline demo"). [seedDemo]
     * decides whether the bundled dataset is written, and only the offline mode sets it (F1): a
     * server-backed account must never receive sample rows, connected mailbox or not.
     */
    suspend operator fun invoke(
        accountId: String,
        displayName: String? = null,
        mailboxLabel: String? = null,
        isDemo: Boolean = false,
        seedDemo: Boolean = false,
        googleLinked: Boolean = false,
        needsOnboarding: Boolean = false,
    ): Outcome<Session> {
        if (accountId.isBlank()) {
            return Outcome.Failure(AppError.Validation(AppErrorRules.NOT_SIGNED_IN))
        }
        val session = Session(
            ownerId = OwnerIdFactory.ownerIdFor(accountId),
            displayName = displayName,
            mailboxLabel = mailboxLabel,
            signedInAt = clock.now(),
            isDemo = isDemo,
            googleLinked = googleLinked,
            needsOnboarding = needsOnboarding,
        )
        sessions.signIn(session)
        if (seedDemo) {
            runCatching { demoData.seedIfNeeded(session.ownerId) }
        }
        // The background checks are per owner: signing in starts them, signing out cancels them.
        runCatching { autoSync?.ensureScheduled(session.ownerId) }
        runCatching { autoCategory?.ensureScheduled(session.ownerId) }
        return Outcome.Success(session)
    }
}

/**
 * FR-05 sign-out: disconnect the mailbox and drop the owner's financial cache so nothing can leak
 * into the next session. The consent ledger is an audit record and is kept.
 */
class SignOutUseCase @Inject constructor(
    private val sessions: SessionRepository,
    private val gmailSource: GmailSource,
    private val gmailConnection: GmailConnectionRepository,
    private val transactions: TransactionRepository,
    private val summaries: SummaryRepository,
    private val analyses: AnalysisRepository,
    private val imports: ImportRepository,
    private val backendSessions: BackendSessionRepository,
    private val appPasswordVault: AppPasswordVault,
    private val clock: ClockProvider,
    /** Optional so existing tests/doubles keep compiling; the app always binds real ones. */
    private val autoSync: AutoSyncScheduler? = null,
    private val syncCursors: SyncCursorStore? = null,
    private val syncStatus: SyncStatusHolder? = null,
    private val autoCategory: AutoCategoryScheduler? = null,
    private val categoryStatus: CategoryStatusHolder? = null,
    /** Optional so existing tests/doubles keep compiling; the app always binds the real journal. */
    private val importUploadJournal: ImportUploadJournal? = null,
    /** Optional so legacy tests keep compiling; the app binds the push coordinator. */
    private val pushRegistration: PushRegistrationCoordinator? = null,
) {

    suspend operator fun invoke(ownerId: String): Outcome<Unit> {
        // Device revocation must happen while the server token is still valid, so it precedes the
        // session invalidation below. Best-effort: sign-out must succeed offline too.
        runCatching { pushRegistration?.revoke(ownerId) }
        // FR-05: invalidate the server session before the local token cache is dropped.
        runCatching { backendSessions.revoke() }
        // CR-003: ordinary sign-out closes the transport but preserves the owner-scoped Gmail
        // credential and connection metadata for the next login of this owner.
        runCatching { gmailSource.disconnect() }
        // Preserve the link metadata and credential, but never leave a stale CONNECTED claim.
        runCatching {
            gmailConnection.get(ownerId)?.let {
                gmailConnection.save(it.copy(state = GmailConnectionState.DISCONNECTED, updatedAt = clock.now()))
            }
        }
        transactions.deleteAll(ownerId)
        summaries.deleteAll(ownerId)
        analyses.deleteAll(ownerId)
        imports.deleteAll(ownerId)
        // Durable sync state is per owner: cancel queued work, drop the cursor and clear the status
        // so nothing from this session can be reported as a success for the next one.
        runCatching { autoSync?.cancelAll() }
        runCatching { syncCursors?.clear(ownerId) }
        // P1 follow-up: a pending upload snapshot must not survive the session that owned it.
        runCatching { importUploadJournal?.clearPending(ownerId) }
        runCatching { syncStatus?.reset() }
        runCatching { autoCategory?.cancelAll() }
        runCatching { categoryStatus?.reset() }
        sessions.signOut()
        return Outcome.Success(Unit)
    }
}

/**
 * FR-06/FR-07/FR-10 connect: authorization must succeed before the mailbox is usable, and the
 * recorded state always mirrors what actually happened.
 */
class ConnectGmailUseCase @Inject constructor(
    private val gmailSource: GmailSource,
    private val mailboxLabelProvider: GmailMailboxLabelProvider,
    private val consents: ConsentRepository,
    private val connections: GmailConnectionRepository,
    private val sessions: SessionRepository,
    private val clock: ClockProvider,
) {

    suspend operator fun invoke(ownerId: String): Outcome<GmailConnection> {
        if (sessions.current()?.ownerId != ownerId) {
            return Outcome.Failure(AppError.Conflict("owner_changed"))
        }
        val consent = consents.latest(ownerId, ConsentPurpose.GMAIL_READ)
        if (consent?.isGranted != true) {
            return Outcome.Failure(AppError.Validation(AppErrorRules.CONSENT_REQUIRED))
        }

        val authorization = gmailSource.authorize()
        if (sessions.current()?.ownerId != ownerId) {
            return Outcome.Failure(AppError.Conflict("owner_changed"))
        }
        val now = clock.now()
        if (authorization is Outcome.Failure) {
            val state = when (authorization.error) {
                is AppError.Configuration -> GmailConnectionState.UNAVAILABLE
                is AppError.PermissionRequired -> GmailConnectionState.REAUTHORIZATION_REQUIRED
                else -> GmailConnectionState.UNAVAILABLE
            }
            val existing = connections.get(ownerId)
            connections.save(
                (existing ?: GmailConnection.disconnected(ownerId, now)).copy(
                    state = state,
                    updatedAt = now,
                ),
            )
            return Outcome.Failure(authorization.error)
        }

        if (sessions.current()?.ownerId != ownerId) {
            return Outcome.Failure(AppError.Conflict("owner_changed"))
        }
        val label = mailboxLabelProvider.mailboxLabel()
        val connection = (connections.get(ownerId) ?: GmailConnection.disconnected(ownerId, now)).copy(
            state = GmailConnectionState.CONNECTED,
            mailboxLabel = label,
            scope = GmailConnection.IMAP_SCOPE,
            connectedAt = now,
            updatedAt = now,
        )
        connections.save(connection)
        sessions.updateMailbox(ownerId, label)
        return Outcome.Success(connection)
    }
}

/**
 * FR-46 disconnect: the local state and token are cleared first, then the grant is revoked where
 * the provider supports it. A revoke failure is surfaced so the UI can tell the user the
 * provider-side grant may still exist.
 */
class DisconnectGmailUseCase @Inject constructor(
    private val gmailSource: GmailSource,
    private val connections: GmailConnectionRepository,
    private val sessions: SessionRepository,
    private val appPasswordVault: AppPasswordVault,
    private val clock: ClockProvider,
    /** Optional so existing doubles keep compiling; the app always binds the real schedulers. */
    private val autoSync: AutoSyncScheduler? = null,
    private val autoCategory: AutoCategoryScheduler? = null,
    private val syncCursors: SyncCursorStore? = null,
    private val syncStatus: SyncStatusHolder? = null,
    private val categoryStatus: CategoryStatusHolder? = null,
    private val importUploadJournal: ImportUploadJournal? = null,
) {

    suspend operator fun invoke(ownerId: String): Outcome<Unit> {
        val revoke = gmailSource.disconnect()
        // Without a mailbox a scheduled check has nothing to read: stop it before the credential
        // disappears so no queued work runs against a vault entry that is already gone.
        runCatching { autoSync?.cancelAll() }
        runCatching { autoCategory?.cancelAll() }
        runCatching { syncCursors?.clear(ownerId) }
        // P1 follow-up: the pending snapshot belongs to the mailbox being disconnected.
        runCatching { importUploadJournal?.clearPending(ownerId) }
        runCatching { syncStatus?.reset() }
        runCatching { categoryStatus?.reset() }
        // CR-003: explicit disconnect forgets only this owner's credential.
        runCatching { appPasswordVault.clear(ownerId) }
        val now = clock.now()
        val existing = connections.get(ownerId)
        connections.save(
            (existing ?: GmailConnection.disconnected(ownerId, now)).copy(
                state = GmailConnectionState.DISCONNECTED,
                mailboxLabel = null,
                connectedAt = null,
                updatedAt = now,
            ),
        )
        sessions.updateMailbox(ownerId, null)
        return revoke
    }
}

/**
 * FR-47/FR-48 deletion: requires a recent re-authentication, blocks sync while in flight, clears
 * every owner-scoped store and records the completion. The retention explanation is UI copy, so
 * the domain only exposes the state.
 */
class RequestDeletionUseCase @Inject constructor(
    private val deletion: DeletionRepository,
    private val transactions: TransactionRepository,
    private val summaries: SummaryRepository,
    private val analyses: AnalysisRepository,
    private val imports: ImportRepository,
    private val consents: ConsentRepository,
    private val gmailConnection: GmailConnectionRepository,
    private val sessions: SessionRepository,
    private val clock: ClockProvider,
    private val idGenerator: IdGenerator,
    private val backendDeletion: BackendDeletionSync,
    private val appPasswordVault: AppPasswordVault,
    private val receiptStore: DeletionReceiptStore? = null,
    private val autoSync: AutoSyncScheduler? = null,
    private val autoCategory: AutoCategoryScheduler? = null,
    private val syncStatus: SyncStatusHolder? = null,
    private val categoryStatus: CategoryStatusHolder? = null,
    private val syncCursors: SyncCursorStore? = null,
) {

    suspend operator fun invoke(
        ownerId: String,
        reauthenticatedAt: Instant?,
        serverPassword: String? = null,
        googleIdToken: String? = null,
        googleNonce: String? = null,
    ): Outcome<DeletionResult> {
        val now = clock.now()
        if (reauthenticatedAt == null || now.toEpochMilliseconds() - reauthenticatedAt.toEpochMilliseconds() > REAUTH_WINDOW_MILLIS) {
            // FR-47: recent re-authentication is a precondition, not a hint.
            return Outcome.Failure(AppError.Validation(AppErrorRules.REAUTH_REQUIRED))
        }

        val googleProof = !googleIdToken.isNullOrBlank() && !googleNonce.isNullOrBlank()
        val serverAck: BackendDeletionAck? = if (backendDeletion.isEnabled) {
            if (!googleProof && serverPassword.isNullOrBlank()) {
                return Outcome.Failure(AppError.Validation(AppErrorRules.REAUTH_REQUIRED))
            }
            when (
                val ack = runCatching {
                    backendDeletion.request(
                        ownerId = ownerId,
                        password = serverPassword.orEmpty(),
                        googleIdToken = googleIdToken,
                        googleNonce = googleNonce,
                    )
                }.getOrNull()
            ) {
                is Outcome.Success -> ack.value
                is Outcome.Failure -> return Outcome.Failure(ack.error)
                null -> return Outcome.Failure(AppError.Network("deletion_request_failed"))
            }
        } else {
            null
        }
        // Persist recovery data before any destructive local cleanup. A server-backed deletion is
        // not "completed" merely because the local database was cleared.
        val requestId = serverAck?.id?.takeIf { it.isNotBlank() } ?: idGenerator.newId()
        var request = DeletionRequest(
            id = requestId,
            ownerId = ownerId,
            state = if (serverAck != null) DeletionState.IN_PROGRESS else DeletionState.REQUESTED,
            requestedAt = now,
            reauthenticatedAt = reauthenticatedAt,
            completedAt = null,
        )
        deletion.save(request)
        serverAck?.receiptToken?.let { receiptStore?.save(ownerId, it) }

        return runCatching {
            // Stop background work first: a deletion that clears stores while a worker is uploading
            // would let the worker re-create rows for an owner who just left.
            runCatching { autoSync?.cancelAll() }
            runCatching { autoCategory?.cancelAll() }
            runCatching { syncStatus?.reset() }
            runCatching { categoryStatus?.reset() }
            // A watermark that outlives the account would make the next session skip mail whose
            // transactions were just deleted.
            runCatching { syncCursors?.clear(ownerId) }
            transactions.deleteAll(ownerId)
            summaries.deleteAll(ownerId)
            analyses.deleteAll(ownerId)
                imports.deleteAll(ownerId)
            gmailConnection.deleteAll(ownerId)
            consents.deleteAll(ownerId)
            appPasswordVault.clear(ownerId)
            sessions.signOut()

            val completed = request.copy(state = DeletionState.COMPLETED, completedAt = clock.now())
            deletion.save(completed)
            Outcome.Success(
                DeletionResult(
                    request = completed,
                    serverSlaDays = serverAck?.slaDays,
                    serverState = serverAck?.state,
                    serverReceipt = serverAck?.receiptToken,
                    deviceOnly = serverAck == null,
                ),
            )
        }.getOrElse { error ->
            val failed = request.copy(state = DeletionState.FAILED, failureCode = error::class.simpleName)
            deletion.save(failed)
            Outcome.Failure(AppError.Storage("deletion_failed"))
        }
    }

    private companion object {
        const val REAUTH_WINDOW_MILLIS = 5 * 60 * 1000L
    }
}
