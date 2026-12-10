package com.pam.recap.data.notification

import com.pam.recap.data.notification.PamPendingTarget.Overview
import com.pam.recap.data.notification.PamPendingTarget.TransactionDetail
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * A widget target carries only a bank key and a WIB month, so the gate redirect may read it without
 * consuming it and apply it once the session is Ready. Notification targets carry transaction ids
 * and must still be cleared at the sign-in boundary.
 */
class PendingNavigationTest {

    @After
    fun tearDown() = PamPendingNavigation.clear()

    @Test
    fun `peek keeps the target for the gate redirect`() {
        val target = Overview(bank = "jago", monthId = "2026-12")
        PamPendingNavigation.emit(target)

        assertEquals(target, PamPendingNavigation.peek())
        assertEquals(target, PamPendingNavigation.peek())
        assertEquals(target, PamPendingNavigation.consume())
        assertNull(PamPendingNavigation.consume())
    }

    @Test
    fun `a notification target is not an overview`() {
        PamPendingNavigation.emit(TransactionDetail("tx_1"))

        val peeked = PamPendingNavigation.peek()
        assertEquals(TransactionDetail("tx_1"), peeked)
        // The NeedsSignIn branch keeps only Overview; anything else is owner-scoped and cleared.
        assertEquals(false, peeked is Overview)
    }

    @Test
    fun `clear drops a parked widget target`() {
        PamPendingNavigation.emit(Overview(bank = "bri", monthId = "2026-11"))
        PamPendingNavigation.clear()

        assertNull(PamPendingNavigation.peek())
        assertNull(PamPendingNavigation.consume())
    }
}
