package com.pam.recap.ui.feature.settings

import androidx.annotation.StringRes
import com.pam.recap.R

/**
 * R-08: the receipt states the backend reports for a deletion request, mapped to shipped copy.
 *
 * PENDING and COMPLETED keep their existing text. CANCELLED means the owner withdrew the request
 * before the sweep ran: the account and its data stay active, and deleting again needs a new
 * request. Any unrecognised state keeps the PENDING copy so the screen never claims completion or
 * cancellation it cannot prove.
 */
enum class DeletionStatusPhase(
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
) {
    PENDING(R.string.deletion_status_pending, R.string.deletion_status_body_pending),
    COMPLETED(R.string.deletion_status_completed, R.string.deletion_status_body_completed),
    CANCELLED(R.string.deletion_status_cancelled, R.string.deletion_status_body_cancelled),
    ;

    companion object {
        /** Pure mapping from the contract token; uppercase is the only form the API sends. */
        fun from(state: String?): DeletionStatusPhase = when (state) {
            "COMPLETED" -> COMPLETED
            "CANCELLED" -> CANCELLED
            else -> PENDING
        }
    }
}
