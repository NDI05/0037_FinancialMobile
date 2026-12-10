package com.pam.recap.data.security

import android.content.Context
import androidx.core.content.edit
import com.pam.recap.core.security.WrappedSecretStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The deletion receipt is a bearer status token. It is wrapped by the same Keystore-backed store as
 * the session, keyed per owner, so logout and app restart do not destroy the ability to read server
 * status while no financial access is granted.
 *
 * The device-wide "last" pointer also records which owner it belongs to, plus the account that last
 * used this install. [readSignedOut] only releases the receipt when those two agree: on a shared
 * device account B must not see account A's deletion status just because A's receipt is still the
 * most recent one stored. The raw token never leaves this class unless the caller is entitled to it.
 */
@Singleton
class DeletionReceiptStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val wrappedSecrets: WrappedSecretStore,
) {
    private val prefs get() = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(ownerId: String, receipt: String) {
        val wrapped = runCatching {
            wrappedSecrets.wrap(receipt.encodeToByteArray()).also {
                prefs.edit(commit = true) {
                    putString(key(ownerId), it)
                    // R-08: the session is revoked when the request is accepted, so the status
                    // screen must still find the receipt after sign-out.
                    putString(LAST_KEY, it)
                    // Provenance for the signed-out surface: an accepted deletion is requested by
                    // the authenticated owner. The account-last-used marker is owned by the session
                    // gate, not by saving a receipt, so a late 202 cannot revive a signed-out CTA
                    // after another account signed in on this device.
                    putString(LAST_OWNER_KEY, ownerId)
                }
            }
        }.isSuccess
        if (!wrapped) clear(ownerId)
    }

    fun read(ownerId: String): String? {
        val wrapped = prefs.getString(key(ownerId), null) ?: return null
        return runCatching { wrappedSecrets.unwrap(wrapped).decodeToString() }.getOrNull()
    }

    /** Receipt of the most recent deletion, readable after the owner's session is gone. */
    fun readLast(): String? {
        val wrapped = prefs.getString(LAST_KEY, null) ?: return null
        return runCatching { wrappedSecrets.unwrap(wrapped).decodeToString() }.getOrNull()
    }

    /** Owner the [readLast] receipt belongs to, or null when the install predates provenance. */
    fun readLastOwner(): String? = prefs.getString(LAST_OWNER_KEY, null)

    /**
     * The account that last used this install, recorded before the gate finishes its network check
     * so the sign-in screen already treats a returning account as the device's account.
     *
     * Also adopts a pre-provenance receipt when the owner-keyed copy proves it is the same token:
     * an install upgraded from before these markers still knows the last receipt belongs to the
     * owner whose own key holds the identical secret. Without that proof nothing is adopted.
     */
    fun markActiveOwner(ownerId: String) {
        if (ownerId.isBlank()) return
        val adopted = adoptLegacyReceipt(ownerId)
        if (ownerId == readActiveOwner() && !adopted) return
        prefs.edit(commit = true) {
            putString(ACTIVE_OWNER_KEY, ownerId)
            if (adopted) putString(LAST_OWNER_KEY, ownerId)
        }
    }

    fun readActiveOwner(): String? = prefs.getString(ACTIVE_OWNER_KEY, null)

    private fun adoptLegacyReceipt(ownerId: String): Boolean {
        if (readLastOwner() != null) return false
        val last = readLast() ?: return false
        return read(ownerId) == last
    }

    /**
     * Receipt the signed-out sign-in screen may reopen on the user's behalf.
     *
     * Returns null when the last receipt has no known owner (for example an install from before
     * provenance was recorded) or belongs to a different account than the one that used the device
     * last. Without that match the signed-out shortcut stays hidden: no other account's status is
     * shown, and the owner can still reach it from Settings after signing in again.
     */
    fun readSignedOut(): String? {
        val receiptOwner = readLastOwner() ?: return null
        val activeOwner = readActiveOwner() ?: return null
        if (receiptOwner != activeOwner) return null
        return readLast()
    }

    fun clear(ownerId: String) {
        prefs.edit(commit = true) { remove(key(ownerId)) }
    }

    fun clearLast() {
        // Provenance of the last receipt goes with it; the account-last-used marker is separate and
        // must survive so "forget receipt" cannot re-open another owner's status by accident.
        prefs.edit(commit = true) {
            remove(LAST_KEY)
            remove(LAST_OWNER_KEY)
        }
    }

    private fun key(ownerId: String) = "deletion_receipt_$ownerId"

    private companion object {
        const val PREFS_NAME = "pam_backend_session"
        const val LAST_KEY = "deletion_receipt_last"
        const val LAST_OWNER_KEY = "deletion_receipt_last_owner"
        const val ACTIVE_OWNER_KEY = "deletion_receipt_active_owner"
    }
}
