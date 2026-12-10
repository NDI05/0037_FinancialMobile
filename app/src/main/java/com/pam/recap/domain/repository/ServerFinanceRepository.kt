package com.pam.recap.domain.repository

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.model.Transaction
import java.time.LocalDate
import kotlin.time.Instant

/** Owner-scoped category identity returned by the v0.4 server. */
data class ServerCategory(
    val id: String,
    val code: String,
    val label: String,
    val kind: String,
    val isBuiltin: Boolean = false,
    val color: String? = null,
    val attributes: Map<String, String> = emptyMap(),
    val revision: Int = 0,
)

/** A custom category write; built-ins reject edits/deletes on the server. */
data class CategoryDraft(
    val code: String,
    val label: String,
    val kind: String,
    val color: String? = null,
    val attributes: Map<String, String> = emptyMap(),
)

data class CategoryPatch(
    val revision: Int,
    val label: String? = null,
    val kind: String? = null,
    val color: String? = null,
    val attributes: Map<String, String>? = null,
)

/** One page of the C10 category search envelope; [scanned] counts rows before the page cut. */
data class ServerCategoryPage(
    val items: List<ServerCategory>,
    val nextCursor: String? = null,
    val scanned: Int = 0,
    /** The server scan hit its cap; some matches may be beyond the page even without a cursor. */
    val truncated: Boolean = false,
)

/** One owner bank or catalog entry, as returned by the v0.3 bank endpoints. */
data class BankOption(
    val id: String,
    val displayName: String,
    val stableCode: String? = null,
    val catalogId: String? = null,
    val isActive: Boolean = true,
    val importSupport: BankImportSupport = BankImportSupport(),
    /** Reviewed catalog aliases, used by the client-side picker search (FR-84). */
    val aliases: List<String> = emptyList(),
    /** Only custom ("Bank Lain") banks carry a renameable custom name. */
    val customName: String? = null,
    /** ISO timestamp when an archived bank was archived; null for an active bank. */
    val archivedAt: String? = null,
) {
    val isCustom: Boolean get() = catalogId == null

    /** True when no reviewed import source exists, so every row must be manual (FR-96). */
    val isManualOnly: Boolean
        get() = !importSupport.qris && !importSupport.transfer && !importSupport.biFast
}

/** One Daftar/agent bank choice: exactly one of the two fields is populated. */
sealed interface BankSelection {
    data class Catalog(val catalogId: String) : BankSelection

    data class Custom(val customName: String) : BankSelection
}

/** Which import methods the reviewed source allowlist supports for a bank (FR-89). */
data class BankImportSupport(
    val manual: Boolean = true,
    val qris: Boolean = false,
    val transfer: Boolean = false,
    val biFast: Boolean = false,
)

/** A manual action before the server assigns its final id/revision. */
data class ManualTransactionDraft(
    val direction: String,
    val amountMinor: Long,
    val eventAtEpochMilliseconds: Long,
    val categoryId: String?,
    val description: String,
    val note: String?,
    /** v0.3 requires an owned active bank for every manual row. */
    val bankId: String? = null,
)

/** Outcome of a queue enqueue: how many rows this call added and the total still waiting. */
data class CategoryEnqueueResult(val queued: Int, val pending: Int, val cached: Int = 0)

/** Outcome of one drain attempt: `state` is empty/not_due/drained/budget_exhausted. */
data class CategoryDrainResult(
    val state: String,
    val drained: Int,
    val pending: Int,
    val nextDueAt: Instant? = null,
    /** Jobs the server reported as terminal FAILED in this drain, so the panel can be honest. */
    val failed: Int = 0,
    val failureCode: String? = null,
)

data class ServerTransactionPage(
    val items: List<Transaction>,
    val nextCursor: String? = null,
    /** Rows the server examined for a search, and whether its scan cap cut the result. */
    val scanned: Int = 0,
    val truncated: Boolean = false,
)

/** Partial edit for a server row; omitted fields keep their current value. */
data class TransactionPatch(
    val revision: Int,
    val categoryId: String? = null,
    val description: String? = null,
    val merchantLabel: String? = null,
    val note: String? = null,
    /**
     * Owner-defined string attributes (S3 dynamic fields). The editor is authoritative: the map
     * sent on save replaces the stored attribute set, so an empty map clears it.
     */
    val attributes: Map<String, String> = emptyMap(),
    /** Merchant-repair CAS proof: the fingerprint the client last read. Server-only replacement. */
    val expectedFingerprint: String? = null,
    /** Opaque `UIDVALIDITY:UID`; sent once when the server row predates source references. */
    val sourceRef: String? = null,
)

/**
 * C2A read/write boundary for the existing transaction and summary screens. Implementations call
 * Go; the legacy Room path is a separate, explicit implementation selected only when no server is
 * configured.
 */
data class ServerImportJob(
    val id: String,
    val monthId: String,
    val state: String,
    val matched: Int = 0,
    val imported: Int = 0,
    val duplicates: Int = 0,
    val skipped: Int = 0,
    val unresolved: Int = 0,
)

data class ServerImportCandidate(
    val fingerprint: String,
    val status: String,
    val reason: String? = null,
    val direction: String? = null,
    val amountMinor: Long? = null,
    val eventAtEpochMilliseconds: Long? = null,
    val categoryId: String? = null,
    val parserVersion: String? = null,
    val confidence: Double? = null,
    val description: String? = null,
    val merchantLabel: String? = null,
)

data class ServerImportCounts(
    val matched: Int,
    val imported: Int,
    val duplicates: Int,
    val skipped: Int,
    val unresolved: Int,
    val inputRevision: Int,
    val jobState: String,
)

data class ServerCategoryJob(
    val id: String,
    val transactionId: String,
    val state: String,
    val categoryCode: String? = null,
    val reasonCode: String? = null,
    val errorCode: String? = null,
    val provider: String? = null,
    val model: String? = null,
)

interface ServerFinanceRepository {
    val isEnabled: Boolean

    suspend fun categories(ownerId: String): Outcome<List<ServerCategory>>

    suspend fun createCategory(ownerId: String, draft: CategoryDraft): Outcome<ServerCategory> =
        Outcome.Failure(AppError.Configuration("backend_category_write_not_supported"))

    suspend fun updateCategoryMeta(
        ownerId: String,
        categoryId: String,
        patch: CategoryPatch,
    ): Outcome<ServerCategory> =
        Outcome.Failure(AppError.Configuration("backend_category_write_not_supported"))

    /** Deletes a custom category; [reassignTo] moves rows first, empty means reject when in use. */
    suspend fun deleteCategory(
        ownerId: String,
        categoryId: String,
        reassignTo: String? = null,
    ): Outcome<Unit> = Outcome.Failure(AppError.Configuration("backend_category_write_not_supported"))

    /**
     * C10 owner-scoped category search. The server applies `q` to code and label; a backend without
     * the search envelope reports [AppError.Configuration] so callers keep the local fallback.
     */
    suspend fun searchCategories(
        ownerId: String,
        query: String = "",
        kind: String? = null,
        limit: Int = 50,
        cursor: String? = null,
    ): Outcome<ServerCategoryPage> =
        Outcome.Failure(AppError.Configuration("backend_category_search_not_supported"))

    suspend fun createManual(
        ownerId: String,
        draft: ManualTransactionDraft,
        idempotencyKey: String,
    ): Outcome<Transaction>

    suspend fun listMonth(
        ownerId: String,
        month: JakartaMonth,
        limit: Int = 100,
        cursor: String? = null,
    ): Outcome<ServerTransactionPage>

    /**
     * One server-side page of a filtered search. The cursor belongs to the exact query/month: the
     * caller must drop it whenever any filter changes. A non-null [bankId] narrows the rows to one
     * owner bank; the server rejects a bank that does not belong to this owner. [source] is the
     * contract's MANUAL/EMAIL predicate, so a source chip narrows the query instead of only the
     * already-loaded page. [day] is one WIB calendar day inside [month]; the server filters it
     * before paging and the cursor belongs to the day-filtered query too.
     */
    suspend fun searchMonth(
        ownerId: String,
        month: JakartaMonth,
        query: String = "",
        categoryId: String? = null,
        direction: String? = null,
        limit: Int = 50,
        cursor: String? = null,
        bankId: String? = null,
        source: String? = null,
        day: LocalDate? = null,
    ): Outcome<ServerTransactionPage> = listMonth(ownerId, month, limit, cursor)

    suspend fun updateTransaction(
        ownerId: String,
        transactionId: String,
        patch: TransactionPatch,
    ): Outcome<Transaction> = Outcome.Failure(AppError.Configuration("backend_update_not_supported"))

    /** [revision] enables the server compare-and-swap; null keeps the unconditional delete. */
    suspend fun deleteTransaction(
        ownerId: String,
        transactionId: String,
        revision: Int? = null,
    ): Outcome<Unit> = Outcome.Failure(AppError.Configuration("backend_delete_not_supported"))

    suspend fun get(ownerId: String, transactionId: String): Outcome<Transaction>

    /** Server-mode category correction: PATCH the row with the revision the client loaded so a
     *  concurrent write is refused as a conflict instead of silently overwriting someone else. */
    suspend fun updateCategory(
        ownerId: String,
        transactionId: String,
        categoryId: String,
        revision: Int,
    ): Outcome<Transaction>

    suspend fun summary(ownerId: String, month: JakartaMonth): Outcome<MonthlySummary>

    /**
     * Bank-scoped summary. Defaults to the all-banks call so existing test doubles keep working;
     * the real server implementation overrides it with `?bankId=`.
     */
    suspend fun summary(
        ownerId: String,
        month: JakartaMonth,
        bankId: String?,
    ): Outcome<MonthlySummary> = summary(ownerId, month)

    /**
     * Active owner banks for the bank selector. Defaults to an empty list so legacy test doubles
     * keep compiling; the real server implementation reads `GET /v1/me/banks`.
     */
    suspend fun banks(ownerId: String): Outcome<List<BankOption>> = Outcome.Success(emptyList())

    /** Owner bank list including archived rows, for Pengaturan → Bank (FR-85). */
    suspend fun banks(
        ownerId: String,
        includeArchived: Boolean,
    ): Outcome<List<BankOption>> = banks(ownerId)

    /** Reviewed catalog used by Daftar and Pengaturan → Bank (FR-84). */
    suspend fun bankCatalog(ownerId: String): Outcome<List<BankOption>> =
        Outcome.Failure(AppError.Configuration("backend_bank_catalog_not_supported"))

    /** Adds one catalog bank or one Bank Lain custom name; the server is idempotent (FR-85). */
    suspend fun addBank(
        ownerId: String,
        selection: BankSelection,
    ): Outcome<BankOption> =
        Outcome.Failure(AppError.Configuration("backend_bank_write_not_supported"))

    /** Renames a custom bank and/or archives/restores an owned bank (FR-85). */
    suspend fun updateBank(
        ownerId: String,
        bankId: String,
        customName: String? = null,
        archived: Boolean? = null,
    ): Outcome<BankOption> =
        Outcome.Failure(AppError.Configuration("backend_bank_write_not_supported"))

    suspend fun classifyTransactions(
        ownerId: String,
        transactionIds: List<String>,
    ): Outcome<List<ServerCategoryJob>>

    /**
     * Records eligible candidates for the automatic queue without spending classifier budget. Safe to
     * repeat: the server is idempotent per transaction revision.
     */
    suspend fun enqueueCategories(
        ownerId: String,
        transactionIds: List<String>,
    ): Outcome<CategoryEnqueueResult>

    /**
     * Asks the server to drain its queue. An early or empty drain returns without calling the
     * provider, so this is the only call needed to learn the backlog and the next due time.
     */
    suspend fun drainCategories(ownerId: String): Outcome<CategoryDrainResult>

    suspend fun createImportJob(
        ownerId: String,
        month: JakartaMonth,
        templateVersion: String,
    ): Outcome<ServerImportJob>

    suspend fun importBatch(
        ownerId: String,
        jobId: String,
        batchKey: String,
        pageOrdinal: Int,
        candidates: List<ServerImportCandidate>,
    ): Outcome<ServerImportCounts>

    suspend fun finalizeImportJob(
        ownerId: String,
        jobId: String,
        state: String,
        errorCode: String? = null,
    ): Outcome<ServerImportJob>

}

