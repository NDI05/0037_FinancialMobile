package com.pam.recap.ui.selection

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The bank scope the owner is currently looking at, shared by Beranda, Transaksi and Analisis.
 *
 * Beranda swipes change only this selection (FR-78), a card tap carries it into Transaksi, and the
 * analysis screen reads the same value so a per-bank analysis can never silently turn into the
 * all-banks aggregate. `null` means the explicit "Semua bank" scope.
 *
 * The store is per-process UI state, keyed by owner: a sign-out/account switch must not leak one
 * account's bank selection into another's screens.
 */
@Singleton
class ActiveBankStore @Inject constructor() {

    private val _selection = MutableStateFlow<Selection?>(null)

    val selection: StateFlow<Selection?> = _selection.asStateFlow()

    /** The selected row for [ownerId], or `null` when no bank scope was chosen yet. */
    fun current(ownerId: String): Selection? = _selection.value?.takeIf { it.ownerId == ownerId }

    /** Records the bank chosen on Beranda or Transaksi; [bankId] null is "Semua bank". */
    fun select(ownerId: String, bankId: String?, bankName: String?) {
        _selection.value = Selection(ownerId, bankId, bankName)
    }

    fun clear() {
        _selection.value = null
    }

    data class Selection(
        val ownerId: String,
        val bankId: String?,
        val bankName: String?,
    )
}
