package com.pam.recap.ui.navigation

import android.content.Context
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.toRoute
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.data.notification.PamPendingNavigation
import com.pam.recap.data.notification.PamPendingTarget
import com.pam.recap.domain.model.Session
import com.pam.recap.ui.session.GateState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * FR-101 cold widget launch. The device bug was a two-step navigation race: the first redirect
 * opened the scoped Ringkasan, then a later gate emission still saw Splash in the composition
 * snapshot and replaced it with a bare `Overview()`. Because `replaceWith` is single-top, that
 * replacement reused the same entry and overwrote bank/month with nulls, so a Jago 4x2 tap showed
 * the first bank (Mandiri). These tests drive the real Navigation Compose destinations.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetColdLaunchRoutingTest {

    private val session = Session(
        ownerId = "u_owner",
        displayName = "Andhika",
        mailboxLabel = "andhika@example.test",
        signedInAt = Instant.parse("2026-03-01T02:00:00Z"),
        isDemo = false,
    )
    private val readyGate = GateState.Ready(session)

    @Before
    fun setUp() = PamPendingNavigation.clear()

    @After
    fun tearDown() = PamPendingNavigation.clear()

    private fun controller(): NavHostController {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return NavHostController(context).apply {
            navigatorProvider.addNavigator(ComposeNavigator())
            graph = createGraph(startDestination = PamDestination.Splash) {
                composable<PamDestination.Splash> { }
                composable<PamDestination.Welcome> { }
                composable<PamDestination.Onboarding> { }
                composable<PamDestination.Overview> { }
                composable<PamDestination.Settings> { }
                composable<PamDestination.Transactions> { }
            }
        }
    }

    @Test
    fun `cold widget redirect opens Ringkasan on the widget scope for every bank`() {
        listOf(
            "jago" to "2026-12",
            "mandiri" to "2026-11",
            "bri" to "2026-10",
        ).forEach { (bank, month) ->
            val nav = controller()
            val splash = nav.currentBackStackEntry?.destination

            val redirect = entryRedirect(
                gate = readyGate,
                destination = splash,
                pending = PamPendingTarget.Overview(bank = bank, monthId = month),
            )

            assertEquals(PamDestination.Overview(monthId = month, bank = bank), redirect)
        }
    }

    @Test
    fun `a parked widget scope survives a stale Splash emission`() {
        val nav = controller()
        nav.navigate(PamDestination.Welcome)
        val staleSplash = nav.currentBackStackEntry?.destination
        PamPendingNavigation.emit(PamPendingTarget.Overview(bank = "jago", monthId = "2026-12"))

        val first = entryRedirect(readyGate, staleSplash, PamPendingNavigation.peek())
        assertEquals(PamDestination.Overview(monthId = "2026-12", bank = "jago"), first)
        nav.replaceWith(first!!)

        // The composition snapshot can still report Splash after the scoped entry landed. Folding
        // the retained target into that emission must yield the same scope, never a bare Overview.
        val staleAgain = entryRedirect(readyGate, staleSplash, PamPendingNavigation.peek())
        assertEquals(PamDestination.Overview(monthId = "2026-12", bank = "jago"), staleAgain)
        assertEquals("2026-12", nav.currentBackStackEntry?.toRoute<PamDestination.Overview>()?.monthId)
        assertEquals("jago", nav.currentBackStackEntry?.toRoute<PamDestination.Overview>()?.bank)
        // The redirect only peeks; delivery still owns consumption.
        assertEquals(
            PamPendingTarget.Overview(bank = "jago", monthId = "2026-12"),
            PamPendingNavigation.peek(),
        )
    }

    @Test
    fun `a forced replace re-applies the same scope on a fresh entry`() {
        val nav = controller()
        nav.replaceWith(PamDestination.Overview(monthId = "2026-12", bank = "jago"))
        val first = nav.currentBackStackEntry?.id

        // A warm widget tap after the owner swiped to another bank: the route arguments still say
        // jago, but the live card is Mandiri. The tap must still re-apply jago, so the entry has to
        // be fresh even though the arguments match.
        nav.replaceWith(
            PamDestination.Overview(monthId = "2026-12", bank = "jago"),
            forceNewEntry = true,
        )

        val second = nav.currentBackStackEntry?.id
        assertNotEquals(first, second)
        assertEquals(
            "jago",
            nav.currentBackStackEntry?.toRoute<PamDestination.Overview>()?.bank,
        )
    }

    @Test
    fun `a forced replace leaves a non-overview screen for the widget scope`() {
        val nav = controller()
        nav.replaceWith(PamDestination.Settings)

        nav.replaceWith(
            PamDestination.Overview(monthId = "2026-12", bank = "jago"),
            forceNewEntry = true,
        )

        assertEquals(
            "jago",
            nav.currentBackStackEntry?.toRoute<PamDestination.Overview>()?.bank,
        )
    }

    @Test
    fun `a widget scope stays parked while auth or onboarding owns the gate`() {
        val pending = PamPendingTarget.Overview(bank = "jago", monthId = "2026-12")
        PamPendingNavigation.emit(pending)
        val signedOut = entryRedirect(
            gate = GateState.NeedsSignIn,
            destination = controller().currentBackStackEntry?.destination,
            pending = pending,
        )
        assertEquals(PamDestination.Welcome, signedOut)

        val onboarding = entryRedirect(
            gate = GateState.NeedsOnboarding(session.copy(needsOnboarding = true)),
            destination = controller().currentBackStackEntry?.destination,
            pending = pending,
        )
        assertEquals(PamDestination.Onboarding, onboarding)
        // The redirect peeks; the target is still there for the Ready emission and the poll.
        assertEquals(pending, PamPendingNavigation.peek())
    }

    @Test
    fun `notification targets never borrow the widget scope`() {
        val redirect = entryRedirect(
            gate = readyGate,
            destination = controller().currentBackStackEntry?.destination,
            pending = PamPendingTarget.TransactionDetail("tx_1"),
        )

        assertEquals(PamDestination.Overview(), redirect)
    }

    @Test
    fun `a working screen gets no redirect and keeps its scope`() {
        val nav = controller()
        nav.replaceWith(PamDestination.Overview(monthId = "2026-12", bank = "jago"))

        assertNull(
            entryRedirect(readyGate, nav.currentBackStackEntry?.destination, null),
        )
    }
}
