package com.pam.recap.domain.repository

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Owner-scoped invalidation after Pengaturan → Bank or Daftar changed the bank set.
 *
 * Beranda rebuilds its carousel from the new active banks and Transaksi reloads its filter list,
 * without polling or a process restart. Bank identity is client metadata, so this is intentionally
 * separate from [FinanceRefreshBus], which invalidates a month's financial totals.
 */
object BankChangeBus {
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events

    fun notify(ownerId: String) {
        _events.tryEmit(ownerId)
    }
}
