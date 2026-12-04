package com.pam.recap.data.widget

import com.pam.recap.core.time.ClockProvider
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.repository.ServerFinanceRepository
import com.pam.recap.domain.repository.SessionRepository
import com.pam.recap.domain.repository.TransactionRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * CR-010 + R-07: builds the private aggregates that home-screen widgets render. FR-100 links each
 * widget to one bank, so a snapshot is written per configured bank; a Mandiri widget and a Jago
 * widget show their own Ringkasan totals instead of the all-bank figure.
 *
 * It records monthly totals only — no transaction rows, merchants, account numbers or email
 * addresses — and never calls the AI layer.
 *
 * Refresh triggers are owned by [HomeSurfaceCoordinator]: app foreground, session readiness and
 * `FinanceRefreshBus` signals. A failure keeps the previous confirmed aggregate and marks the
 * snapshot OFFLINE so the widget can show it with "Diperbarui HH.mm" instead of pretending it is
 * fresh.
 */
@Singleton
class WidgetSnapshotRepository @Inject constructor(
    private val sessions: SessionRepository,
    private val transactions: TransactionRepository,
    private val server: ServerFinanceRepository,
    private val clock: ClockProvider,
    private val store: WidgetSnapshotStore,
) {

    /**
     * Refreshes every configured bank for [ownerId]. A signed-out state is handled by
     * [invalidateForSession] before this call; stale data must not survive logout/account switch.
     */
    suspend fun refreshNow(ownerId: String) {
        val month = JakartaMonth.of(clock)
        store.invalidateOwner(ownerId)
        val banks = store.configuredBanks()
        if (banks.any { store.read(it)?.monthId?.let { id -> id != month.id() } == true }) {
            store.clear()
        }
        // `summary?bankId=` takes the owner bank id (`ub_...`), while a widget stores the reviewed
        // stable code. Resolve once per refresh so a Mandiri widget asks for Mandiri only.
        val resolvedBankIds = if (server.isEnabled) resolveBankIds(ownerId) else emptyMap()
        banks.forEach { bank -> refreshBank(ownerId, month, bank, resolvedBankIds[bank.id]) }
    }

    private suspend fun resolveBankIds(ownerId: String): Map<String, String> =
        when (val result = server.banks(ownerId)) {
            is Outcome.Success -> result.value.mapNotNull { option ->
                val stable = option.stableCode?.lowercase()
                    ?: WidgetBank.entries
                        .firstOrNull { it.displayName.equals(option.displayName, ignoreCase = true) }
                        ?.id
                    ?: return@mapNotNull null
                stable to option.id
            }.toMap()
            is Outcome.Failure -> emptyMap()
        }

    private suspend fun refreshBank(
        ownerId: String,
        month: JakartaMonth,
        bank: WidgetBank,
        resolvedBankId: String?,
    ) {
        val existing = store.read(bank)
        val retained = existing?.takeIf {
            it.ownerId == ownerId && it.monthId == month.id() && it.hasAmounts
        }

        val now = clock.now().toEpochMilliseconds()
        if (retained == null) {
            store.save(
                WidgetSnapshot(
                    ownerId = ownerId,
                    bank = bank,
                    monthId = month.id(),
                    transactionCount = null,
                    status = WidgetSnapshotStatus.LOADING,
                    updatedAtEpochMs = null,
                    confirmed = false,
                ),
            )
        }

        val totals = loadConfirmedTotals(ownerId, month, bank, resolvedBankId)
        if (totals != null) {
            val previousOutflow = loadPreviousOutflow(ownerId, month, bank, resolvedBankId)
            store.save(
                WidgetSnapshot(
                    ownerId = ownerId,
                    bank = bank,
                    monthId = month.id(),
                    transactionCount = totals.transactionCount,
                    status = if (totals.transactionCount == 0) {
                        WidgetSnapshotStatus.EMPTY
                    } else {
                        WidgetSnapshotStatus.AVAILABLE
                    },
                    updatedAtEpochMs = now,
                    confirmed = true,
                    grossInflowMinor = totals.grossInflowMinor,
                    grossOutflowMinor = totals.grossOutflowMinor,
                    netCashFlowMinor = totals.netCashFlowMinor,
                    previousOutflowMinor = previousOutflow,
                ),
            )
        } else if (retained != null) {
            store.save(
                retained.copy(
                    status = WidgetSnapshotStatus.OFFLINE,
                    confirmed = true,
                ),
            )
        } else {
            store.save(
                WidgetSnapshot(
                    ownerId = ownerId,
                    bank = bank,
                    monthId = month.id(),
                    transactionCount = null,
                    status = WidgetSnapshotStatus.ERROR,
                    updatedAtEpochMs = null,
                    confirmed = false,
                ),
            )
        }
    }

    /** Clears the aggregate as soon as the active owner no longer matches (logout/account switch). */
    fun invalidateForSession(ownerId: String?) {
        store.invalidateOwner(ownerId)
    }

    /**
     * R-07/FR-101: the widget needs the same per-bank/per-month totals as Ringkasan. In server mode
     * the server is the source of truth; a failed call must not fall back to an empty local cache
     * and present "Rp0" as confirmed data.
     */
    private suspend fun loadConfirmedTotals(
        ownerId: String,
        month: JakartaMonth,
        bank: WidgetBank,
        resolvedBankId: String?,
    ): WidgetTotals? {
        if (server.isEnabled) {
            if (resolvedBankId == null) return null
            return when (val result = server.summary(ownerId, month, resolvedBankId)) {
                is Outcome.Success -> WidgetTotals(
                    transactionCount = result.value.transactionCount,
                    grossInflowMinor = result.value.grossInflow.minor,
                    grossOutflowMinor = result.value.grossOutflow.minor,
                    netCashFlowMinor = result.value.netCashFlow.minor,
                )
                is Outcome.Failure -> null
            }
        }
        // The offline demo has a single Mandiri ledger; other banks are honestly empty.
        if (bank != WidgetBank.MANDIRI) return WidgetTotals(0, 0, 0, 0)
        return runCatching {
            val totals = transactions.monthTotals(ownerId, month)
            WidgetTotals(
                transactionCount = totals.transactionCount,
                grossInflowMinor = totals.grossInflow.minor,
                grossOutflowMinor = totals.grossOutflow.minor,
                netCashFlowMinor = totals.grossInflow.minor - totals.grossOutflow.minor,
            )
        }.getOrNull()
    }

    /** FR-100: the 4×2 comparison only exists when the previous month had comparable rows. */
    private suspend fun loadPreviousOutflow(
        ownerId: String,
        month: JakartaMonth,
        bank: WidgetBank,
        resolvedBankId: String?,
    ): Long? {
        val previous = month.previous()
        if (server.isEnabled) {
            if (resolvedBankId == null) return null
            return when (val result = server.summary(ownerId, previous, resolvedBankId)) {
                is Outcome.Success -> result.value.grossOutflow.minor
                    .takeIf { result.value.transactionCount > 0 }
                is Outcome.Failure -> null
            }
        }
        if (bank != WidgetBank.MANDIRI) return null
        return runCatching {
            val totals = transactions.monthTotals(ownerId, previous)
            totals.grossOutflow.minor.takeIf { totals.transactionCount > 0 }
        }.getOrNull()
    }

    private data class WidgetTotals(
        val transactionCount: Int,
        val grossInflowMinor: Long,
        val grossOutflowMinor: Long,
        val netCashFlowMinor: Long,
    )
}
