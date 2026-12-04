package com.pam.recap.data.widget

/**
 * CR-010 / W-01..W-03: the minimal aggregate a home-screen widget may render.
 *
 * One bank per widget (FR-100). All three reviewed banks have a server-side bank dimension, so the
 * config screen can link a widget to any of them; the snapshot is keyed by bank id. No amount,
 * merchant, account number or email is stored here.
 */
enum class WidgetBank(val id: String, val displayName: String) {
    MANDIRI("mandiri", "Mandiri"),
    JAGO("jago", "Jago"),
    BRI("bri", "BRI"),
    ;

    /** Kept for the config UI; every reviewed bank now has a confirmed per-bank summary. */
    val isAvailable: Boolean get() = true

    companion object {
        val available: List<WidgetBank> get() = entries.filter { it.isAvailable }

        fun fromId(value: String?): WidgetBank =
            entries.firstOrNull { it.id == value } ?: MANDIRI
    }
}

/** Snapshot lifecycle, kept explicit so a stale count is never presented as current. */
enum class WidgetSnapshotStatus {
    LOADING,
    AVAILABLE,
    EMPTY,
    OFFLINE,
    ERROR,
}

/**
 * Owner-scoped, month-scoped widget aggregate in private storage.
 *
 * [confirmed] is only true after the server (or the local database) actually answered; that is what
 * separates "0 transaksi tercatat" from "Ringkasan belum tersedia". R-07 needs the signed net cash
 * flow for 2×2 and the gross in/out plus comparison for 4×2, so the aggregate now keeps those IDR
 * amounts — still only monthly totals, never a transaction row, merchant, account number or email.
 */
data class WidgetSnapshot(
    val ownerId: String,
    val bank: WidgetBank,
    val monthId: String,
    val transactionCount: Int?,
    val status: WidgetSnapshotStatus,
    val updatedAtEpochMs: Long?,
    val confirmed: Boolean,
    val grossInflowMinor: Long? = null,
    val grossOutflowMinor: Long? = null,
    val netCashFlowMinor: Long? = null,
    /** Previous month's gross outflow, only when that month was comparable (had rows). */
    val previousOutflowMinor: Long? = null,
) {
    /** R-07: a snapshot without amounts cannot render the 2×2 net figure. */
    val hasAmounts: Boolean get() = netCashFlowMinor != null

    fun asLoading(): WidgetSnapshot = copy(
        transactionCount = null,
        grossInflowMinor = null,
        grossOutflowMinor = null,
        netCashFlowMinor = null,
        previousOutflowMinor = null,
        status = WidgetSnapshotStatus.LOADING,
        confirmed = false,
    )
}
