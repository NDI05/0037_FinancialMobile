package com.pam.recap.ui.feature.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * R-08: locks the shipped copy for all three receipt states in both resource sets. PENDING and
 * COMPLETED keep their pre-existing text; CANCELLED states that the request was withdrawn, the
 * account stays active, and deleting again needs a new request.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "id-rID")
class DeletionStatusCopyTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `indonesian copy keeps pending and completed and explains cancellation`() {
        assertEquals("Sedang diproses", context.getString(R.string.deletion_status_pending))
        assertEquals("Penghapusan selesai", context.getString(R.string.deletion_status_completed))
        assertEquals("Penghapusan dibatalkan", context.getString(R.string.deletion_status_cancelled))
        assertEquals(
            "Permintaan penghapusan ditarik. Akun dan data tetap aktif. " +
                "Untuk menghapus lagi, Anda harus mengajukan permintaan baru.",
            context.getString(R.string.deletion_status_body_cancelled),
        )
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun `english copy keeps pending and completed and explains cancellation`() {
        assertEquals("Processing", context.getString(R.string.deletion_status_pending))
        assertEquals("Deletion complete", context.getString(R.string.deletion_status_completed))
        assertEquals("Deletion cancelled", context.getString(R.string.deletion_status_cancelled))
        assertEquals(
            "The deletion request was withdrawn. Your account and data stay active. " +
                "To delete again, you must submit a new request.",
            context.getString(R.string.deletion_status_body_cancelled),
        )
    }
}
