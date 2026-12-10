package com.pam.recap.ui.navigation

import android.content.Context
import androidx.navigation.NavHostController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.domain.model.Session
import com.pam.recap.ui.session.GateState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * FR-01/FR-51/FR-81/FR-82 gate routing: Splash while checking, Daftar/Masuk without a session,
 * Daftar while onboarding, Ringkasan once full. Consent is an editor, never a gate. The retired
 * pre-session account route must not exist at all, so no path can reach a PAM password form.
 *
 * These tests use the real Navigation Compose destinations, not string stand-ins, because
 * `hasRoute` is what the production predicate relies on.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GateRoutingTest {

    private val session = Session(
        ownerId = "u_owner",
        displayName = "Andhika",
        mailboxLabel = "andhika@example.test",
        signedInAt = Instant.parse("2026-03-01T02:00:00Z"),
        isDemo = false,
    )
    private val readyGate = GateState.Ready(session)
    private val onboardingGate = GateState.NeedsOnboarding(session.copy(needsOnboarding = true))

    private fun controller(): NavHostController {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return NavHostController(context).apply {
            navigatorProvider.addNavigator(ComposeNavigator())
            graph = createGraph(startDestination = PamDestination.Splash) {
                composable<PamDestination.Splash> { }
                composable<PamDestination.Welcome> { }
                composable<PamDestination.Onboarding> { }
                composable<PamDestination.Consent> { }
                composable<PamDestination.Overview> { }
                composable<PamDestination.Settings> { }
                composable<PamDestination.AccountSettings> { }
                composable<PamDestination.Transactions> { }
            }
        }
    }

    private fun NavHostController.at(destination: PamDestination): NavHostController = apply {
        navigate(destination)
    }

    private fun NavHostController.current(): androidx.navigation.NavDestination? =
        currentBackStackEntry?.destination

    @Test
    fun `loading keeps the splash and pulls any other screen back to it`() {
        val nav = controller().at(PamDestination.Settings)

        assertEquals(PamDestination.Splash, gateRedirect(GateState.Loading, nav.current()))
        assertNull(gateRedirect(GateState.Loading, controller().current()))
    }

    @Test
    fun `no session sends a protected screen to the auth screen`() {
        val nav = controller().at(PamDestination.Settings)

        assertEquals(PamDestination.Welcome, gateRedirect(GateState.NeedsSignIn, nav.current()))
    }

    @Test
    fun `no session sends the account editor back to the auth screen`() {
        val nav = controller().at(PamDestination.AccountSettings)

        assertEquals(PamDestination.Welcome, gateRedirect(GateState.NeedsSignIn, nav.current()))
    }

    @Test
    fun `no session leaves the auth screen alone`() {
        val nav = controller().at(PamDestination.Welcome)

        assertNull(gateRedirect(GateState.NeedsSignIn, nav.current()))
    }

    @Test
    fun `an incomplete Google identity goes straight to Daftar`() {
        val nav = controller().at(PamDestination.Consent)

        assertEquals(PamDestination.Onboarding, gateRedirect(onboardingGate, nav.current()))
    }

    @Test
    fun `Daftar does not redirect to itself`() {
        val nav = controller().at(PamDestination.Onboarding)

        assertNull(gateRedirect(onboardingGate, nav.current()))
    }

    @Test
    fun `a full session replaces every entry screen with the overview`() {
        listOf(
            PamDestination.Splash,
            PamDestination.Welcome,
        ).forEach { entry ->
            val nav = controller().at(entry)
            assertEquals(PamDestination.Overview(), gateRedirect(readyGate, nav.current()))
        }
    }

    @Test
    fun `a full session leaves a working screen alone`() {
        val nav = controller().at(PamDestination.Settings)

        assertNull(gateRedirect(readyGate, nav.current()))
    }

    @Test
    fun `a full session keeps the signed-in account editor reachable`() {
        // Pengaturan opens AccountSettings; the gate must not bounce it to Ringkasan or the
        // signed-in owner could never link Google or open the Gmail editor.
        val nav = controller().at(PamDestination.AccountSettings)

        assertNull(gateRedirect(readyGate, nav.current()))
    }

    @Test
    fun `a full session can still open consent to change it`() {
        // The settings/Gmail/analysis surfaces link to Consent. It must stay reachable so Gmail
        // can be granted again after a withdrawal.
        val nav = controller().at(PamDestination.Consent)

        assertNull(gateRedirect(readyGate, nav.current()))
    }

    @Test
    fun `an ended session never keeps a protected screen`() {
        val nav = controller().at(PamDestination.Settings)

        assertEquals(PamDestination.Welcome, gateRedirect(GateState.NeedsSignIn, nav.current()))
    }

    @Test
    fun `there is no pre-session password account destination`() {
        // FR-51 retired PAM passwords. A `PamDestination.Account` subclass would be a route to the
        // old email/password form, so its absence is part of the product contract.
        val destinations = PamDestination::class.java.declaredClasses.map { it.simpleName }

        assertFalse("Account route must stay retired", destinations.contains("Account"))
        assertTrue("the signed-in editor is a different route", destinations.contains("AccountSettings"))
    }

    @Test
    fun `replacing the gate screen leaves nothing behind to go back to`() {
        val nav = controller()
            .at(PamDestination.Welcome)
            .at(PamDestination.Settings)

        nav.replaceWith(PamDestination.Overview())

        assertEquals(PamDestination.Overview(), nav.current()?.let {
            if (it.hasRoute<PamDestination.Overview>()) PamDestination.Overview() else null
        })
        // Nothing under the gate screen: Back cannot restore Welcome or any other protected page.
        assertNull(nav.previousBackStackEntry)
        assertEquals(false, nav.popBackStack())
    }
}
