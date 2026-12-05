package com.pam.recap.ui.feature.status

import com.pam.recap.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Scope-aware status copy: a category failure and a Gmail failure are different facts and must never
 * share the "Akses email dicabut" sentence. Pure resource ids, so no Android runtime is needed.
 */
class UpdateStatusReasonCopyTest {

    @Test
    fun `a category permission failure is not described as a revoked gmail grant`() {
        assertEquals(
            R.string.update_status_reason_category_permission,
            reasonRes("permission_required", AttentionItem.Scope.CATEGORIES),
        )
        assertNotEquals(
            R.string.update_status_reason_permission,
            reasonRes("permission_required", AttentionItem.Scope.CATEGORIES),
        )
    }

    @Test
    fun `a transaction permission failure keeps the gmail reconnect copy`() {
        assertEquals(
            R.string.update_status_reason_permission,
            reasonRes("permission_required", AttentionItem.Scope.TRANSACTIONS),
        )
    }

    @Test
    fun `a disabled classifier explains the server switch instead of a generic failure`() {
        assertEquals(
            R.string.update_status_reason_category_disabled,
            reasonRes("category_unavailable", AttentionItem.Scope.CATEGORIES),
        )
    }

    @Test
    fun `an unknown category code stays a category failure`() {
        assertEquals(
            R.string.update_status_reason_category_failed,
            reasonRes("classifier_broken", AttentionItem.Scope.CATEGORIES),
        )
    }

    @Test
    fun `a missing watermark keeps its own transaction copy`() {
        assertEquals(
            R.string.update_status_reason_watermark,
            reasonRes("watermark_unavailable", AttentionItem.Scope.TRANSACTIONS),
        )
    }
}
