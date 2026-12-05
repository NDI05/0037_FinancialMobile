package com.pam.recap.ui.feature.overview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The pager settles on both an owner swipe and the programmatic scroll that applies a widget scope.
 * Only the swipe may publish back; publishing the programmatic echo flipped Ringkasan between Jago
 * and Mandiri on a cold widget tap (Xiaomi, 5 Dec 2026).
 */
class BankCardsSettledTest {

    @Test
    fun `the initial page is not published as a swipe`() {
        assertTrue(isProgrammaticEcho(page = 0, programmaticTarget = 0))
    }

    @Test
    fun `the scroll that applies a widget scope is not published`() {
        assertTrue(isProgrammaticEcho(page = 1, programmaticTarget = 1))
    }

    @Test
    fun `a page the app did not scroll to is an owner swipe`() {
        assertFalse(isProgrammaticEcho(page = 1, programmaticTarget = 0))
        assertFalse(isProgrammaticEcho(page = 0, programmaticTarget = null))
    }
}
