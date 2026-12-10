package com.pam.recap.data.widget

import android.content.Context
import androidx.annotation.VisibleForTesting
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Private snapshot storage shared by every widget instance for the same bank/period (CR-010).
 *
 * SharedPreferences is intentionally used instead of Room/DataStore: the launcher asks for the
 * snapshot from a non-UI process path where a synchronous, tiny read is the cheapest correct
 * option. R-07 needs the monthly net and gross figures, so those aggregates are stored too — never
 * transaction rows, merchants or identities.
 *
 * FR-100 links each widget instance to exactly one bank, so the aggregate is keyed by bank:
 * two widgets on the same home screen can show Mandiri and Jago without overwriting each other.
 */
@Singleton
class WidgetSnapshotStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        migrateLegacyAggregate()
    }

    fun read(bank: WidgetBank): WidgetSnapshot? {
        val prefix = prefix(bank)
        val ownerId = prefs.getString(prefix + KEY_OWNER, null) ?: return null
        val monthId = prefs.getString(prefix + KEY_MONTH, null) ?: return null
        val status = prefs.getString(prefix + KEY_STATUS, null)
            ?.let { runCatching { WidgetSnapshotStatus.valueOf(it) }.getOrNull() }
            ?: WidgetSnapshotStatus.LOADING
        val count = if (prefs.contains(prefix + KEY_COUNT)) prefs.getInt(prefix + KEY_COUNT, 0) else null
        val updatedAt = if (prefs.contains(prefix + KEY_UPDATED_AT)) {
            prefs.getLong(prefix + KEY_UPDATED_AT, 0L)
        } else {
            null
        }
        return WidgetSnapshot(
            ownerId = ownerId,
            bank = bank,
            monthId = monthId,
            transactionCount = count,
            status = status,
            updatedAtEpochMs = updatedAt,
            confirmed = prefs.getBoolean(prefix + KEY_CONFIRMED, false),
            grossInflowMinor = readLong(prefix + KEY_INFLOW),
            grossOutflowMinor = readLong(prefix + KEY_OUTFLOW),
            netCashFlowMinor = readLong(prefix + KEY_NET),
            previousOutflowMinor = readLong(prefix + KEY_PREV_OUTFLOW),
        )
    }

    fun save(snapshot: WidgetSnapshot) {
        val prefix = prefix(snapshot.bank)
        prefs.edit()
            .putString(prefix + KEY_OWNER, snapshot.ownerId)
            .putString(prefix + KEY_MONTH, snapshot.monthId)
            .putString(prefix + KEY_STATUS, snapshot.status.name)
            .putBoolean(prefix + KEY_CONFIRMED, snapshot.confirmed)
            .apply {
                val count = snapshot.transactionCount
                if (count == null) {
                    remove(prefix + KEY_COUNT)
                } else {
                    putInt(prefix + KEY_COUNT, count)
                }
                val updatedAt = snapshot.updatedAtEpochMs
                if (updatedAt == null) {
                    remove(prefix + KEY_UPDATED_AT)
                } else {
                    putLong(prefix + KEY_UPDATED_AT, updatedAt)
                }
                writeLong(prefix + KEY_INFLOW, snapshot.grossInflowMinor)
                writeLong(prefix + KEY_OUTFLOW, snapshot.grossOutflowMinor)
                writeLong(prefix + KEY_NET, snapshot.netCashFlowMinor)
                writeLong(prefix + KEY_PREV_OUTFLOW, snapshot.previousOutflowMinor)
            }
            .apply()
    }

    /**
     * Clears every bank aggregate but keeps the per-instance bank choices, so a widget keeps its
     * selected bank across logout, account switch and month changes (FR-102).
     */
    fun clear() {
        val editor = prefs.edit()
        prefs.all.keys
            .filterNot { it.startsWith(KEY_WIDGET_BANK_PREFIX) }
            .forEach { editor.remove(it) }
        editor.apply()
    }

    /** Drops aggregates that belong to another owner; a signed-out session clears everything. */
    fun invalidateOwner(ownerId: String?) {
        val owners = WidgetBank.entries.mapNotNull { read(it)?.ownerId }
        if (owners.isEmpty()) return
        if (ownerId == null || owners.any { it != ownerId }) clear()
    }

    /**
     * Banks selected by at least one widget instance. Refresh only needs to fetch these; when no
     * widget has been configured yet the default Mandiri aggregate keeps the preview useful.
     */
    fun configuredBanks(): Set<WidgetBank> {
        val banks = prefs.all.entries
            .filter { it.key.startsWith(KEY_WIDGET_BANK_PREFIX) }
            .mapNotNull { (_, value) -> (value as? String)?.let { WidgetBank.fromId(it) } }
            .toSet()
        return banks.ifEmpty { setOf(WidgetBank.MANDIRI) }
    }

    fun saveWidgetBank(appWidgetId: Int, bank: WidgetBank) {
        prefs.edit().putString(widgetBankKey(appWidgetId), bank.id).apply()
    }

    fun widgetBank(appWidgetId: Int): WidgetBank =
        WidgetBank.fromId(prefs.getString(widgetBankKey(appWidgetId), null))

    @VisibleForTesting
    internal fun clearAllForTest() {
        prefs.edit().clear().apply()
    }

    private fun widgetBankKey(appWidgetId: Int): String = "$KEY_WIDGET_BANK_PREFIX$appWidgetId"

    private fun prefix(bank: WidgetBank): String = "${bank.id}_"

    private fun readLong(key: String): Long? =
        if (prefs.contains(key)) prefs.getLong(key, 0L) else null

    private fun android.content.SharedPreferences.Editor.writeLong(key: String, value: Long?) {
        if (value == null) remove(key) else putLong(key, value)
    }

    /**
     * Builds before the bank dimension shipped stored a single unprefixed aggregate. Move it under
     * Mandiri once, so an upgrading device does not lose its confirmed snapshot before the first
     * refresh completes.
     */
    private fun migrateLegacyAggregate() {
        if (!prefs.contains(KEY_OWNER)) return
        val prefix = prefix(WidgetBank.MANDIRI)
        val editor = prefs.edit()
        prefs.getString(KEY_OWNER, null)?.let { editor.putString(prefix + KEY_OWNER, it) }
        prefs.getString(KEY_MONTH, null)?.let { editor.putString(prefix + KEY_MONTH, it) }
        prefs.getString(KEY_STATUS, null)?.let { editor.putString(prefix + KEY_STATUS, it) }
        prefs.getString(KEY_BANK, null)?.let { editor.putString(prefix + KEY_BANK, it) }
        if (prefs.contains(KEY_COUNT)) {
            editor.putInt(prefix + KEY_COUNT, prefs.getInt(KEY_COUNT, 0))
        }
        if (prefs.contains(KEY_UPDATED_AT)) {
            editor.putLong(prefix + KEY_UPDATED_AT, prefs.getLong(KEY_UPDATED_AT, 0L))
        }
        editor.putBoolean(prefix + KEY_CONFIRMED, prefs.getBoolean(KEY_CONFIRMED, false))
        listOf(KEY_INFLOW, KEY_OUTFLOW, KEY_NET, KEY_PREV_OUTFLOW).forEach { key ->
            if (prefs.contains(key)) editor.putLong(prefix + key, prefs.getLong(key, 0L))
        }
        LEGACY_KEYS.forEach { editor.remove(it) }
        editor.apply()
    }

    private companion object {
        const val PREFS_NAME = "pam_widget_snapshot"
        const val KEY_WIDGET_BANK_PREFIX = "widget_bank_"
        const val KEY_OWNER = "owner_id"
        const val KEY_BANK = "bank"
        const val KEY_MONTH = "month_id"
        const val KEY_COUNT = "transaction_count"
        const val KEY_STATUS = "status"
        const val KEY_CONFIRMED = "confirmed"
        const val KEY_UPDATED_AT = "updated_at"
        const val KEY_INFLOW = "gross_inflow_minor"
        const val KEY_OUTFLOW = "gross_outflow_minor"
        const val KEY_NET = "net_cash_flow_minor"
        const val KEY_PREV_OUTFLOW = "previous_outflow_minor"

        val LEGACY_KEYS = listOf(
            KEY_OWNER,
            KEY_BANK,
            KEY_MONTH,
            KEY_COUNT,
            KEY_STATUS,
            KEY_CONFIRMED,
            KEY_UPDATED_AT,
            KEY_INFLOW,
            KEY_OUTFLOW,
            KEY_NET,
            KEY_PREV_OUTFLOW,
        )
    }
}
