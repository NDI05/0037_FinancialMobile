package com.pam.recap.ui.feature.account

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.GoogleIdToken
import com.pam.recap.domain.model.GoogleSignInResult
import com.pam.recap.domain.model.GoogleNonce
import com.pam.recap.domain.model.Session
import com.pam.recap.testing.FakeAccountRepository
import com.pam.recap.testing.FakeGoogleSignInGateway
import com.pam.recap.testing.FakeSessionRepository
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * FR-51/FR-72: "Akun" is a signed-in editor only. It never signs anyone in, never renders an email
 * or password field, and only offers the Google *link* action for a signed-in owner whose account
 * has no Google identity yet.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountSsoViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val now = Instant.parse("2026-11-24T07:00:00Z")

    private lateinit var accounts: FakeAccountRepository
    private lateinit var sessions: FakeSessionRepository
    private lateinit var gateway: FakeGoogleSignInGateway

    private fun session(ownerId: String = "u_owner", googleLinked: Boolean = false) = Session(
        ownerId = ownerId,
        displayName = "Andhika",
        mailboxLabel = "andhika@example.com",
        signedInAt = now,
        isDemo = false,
        googleLinked = googleLinked,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        accounts = FakeAccountRepository(isBackendEnabled = true, googleSsoEnabled = true)
        sessions = FakeSessionRepository()
        gateway = FakeGoogleSignInGateway()
        accounts.sessionStore = sessions
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AccountViewModel(accounts, sessions, gateway)

    @Test
    fun `signed out account editor offers no sign in and no form`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        assertFalse(vm.state.value.isSignedIn)
        assertFalse(vm.state.value.showGoogleLinkCard)
        assertNull(vm.state.value.signedInLabel)
        // There is no sign-in action on this screen at all: it only edits a live session.
        assertFalse(accounts.calls.any { it.startsWith("googleSignIn") })
        assertTrue(gateway.nonces.isEmpty())
    }

    @Test
    fun `an unlinked signed-in account gets the link card`() = runTest(dispatcher) {
        sessions.signIn(session(googleLinked = false))
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.isSignedIn)
        assertEquals("andhika@example.com", vm.state.value.signedInLabel)
        assertFalse(vm.state.value.googleLinked)
        assertTrue(vm.state.value.showGoogleLinkCard)
    }

    @Test
    fun `a linked account shows the linked state instead of the card`() = runTest(dispatcher) {
        sessions.signIn(session(googleLinked = true))
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.isSignedIn)
        assertTrue(vm.state.value.googleLinked)
        assertFalse(vm.state.value.showGoogleLinkCard)
    }

    @Test
    fun `the link card needs a backend and a configured google client id`() = runTest(dispatcher) {
        sessions.signIn(session())

        gateway.isAvailable = false
        val withoutClient = viewModel()
        advanceUntilIdle()
        assertFalse(withoutClient.state.value.googleSsoEnabled)
        assertFalse(withoutClient.state.value.showGoogleLinkCard)

        gateway.isAvailable = true
        val offline = AccountViewModel(
            FakeAccountRepository(isBackendEnabled = false, googleSsoEnabled = true),
            sessions,
            gateway,
        )
        advanceUntilIdle()
        assertFalse(offline.state.value.showGoogleLinkCard)
    }

    @Test
    fun `linking google catches up with the server truth without changing the session`() =
        runTest(dispatcher) {
            sessions.signIn(session(googleLinked = false))
            val vm = viewModel()
            advanceUntilIdle()
            assertTrue(vm.state.value.showGoogleLinkCard)

            vm.linkGoogle()
            advanceUntilIdle()

            assertTrue(vm.state.value.googleLinked)
            assertTrue(vm.state.value.googleLinkNotice)
            assertNull(vm.state.value.googleLinkError)
            assertFalse(vm.state.value.googleBusy)
            assertEquals("u_owner", sessions.current()?.ownerId)
            assertTrue(sessions.googleLinkedOwners.contains("u_owner"))
            // The nonce comes from the backend and is the one handed to Credential Manager.
            assertEquals(listOf("nonce-fake"), gateway.nonces)
            assertTrue(accounts.calls.contains("googleLink:nonce-fake"))
        }

    @Test
    fun `link conflict keeps the existing session and explains the clash`() = runTest(dispatcher) {
        sessions.signIn(session(googleLinked = false))
        accounts.googleLinkResult = Outcome.Failure(
            AppError.Validation(AppErrorRules.GOOGLE_IDENTITY_CONFLICT),
        )
        val vm = viewModel()
        advanceUntilIdle()

        vm.linkGoogle()
        advanceUntilIdle()

        assertEquals(
            AppErrorRules.GOOGLE_IDENTITY_CONFLICT,
            (vm.state.value.googleLinkError as AppError.Validation).rule,
        )
        assertFalse(vm.state.value.googleLinked)
        assertFalse(vm.state.value.googleLinkNotice)
        assertFalse(vm.state.value.googleBusy)
        // The session/owner is untouched by the 409.
        assertTrue(vm.state.value.isSignedIn)
        assertEquals("u_owner", sessions.current()?.ownerId)
    }

    @Test
    fun `a cancelled google sheet leaves the link card idle without an error`() =
        runTest(dispatcher) {
            sessions.signIn(session(googleLinked = false))
            gateway.result = GoogleSignInResult.Cancelled
            val vm = viewModel()
            advanceUntilIdle()

            vm.linkGoogle()
            advanceUntilIdle()

            assertNull(vm.state.value.googleLinkError)
            assertFalse(vm.state.value.googleBusy)
            assertFalse(vm.state.value.googleLinked)
            assertFalse(accounts.calls.any { it.startsWith("googleLink:") })
            assertTrue(vm.state.value.showGoogleLinkCard)
        }

    @Test
    fun `a failed link is retryable without leaving the screen`() = runTest(dispatcher) {
        sessions.signIn(session(googleLinked = false))
        accounts.googleLinkResult = Outcome.Failure(AppError.Network("backend_unreachable"))
        val vm = viewModel()
        advanceUntilIdle()

        vm.linkGoogle()
        advanceUntilIdle()
        assertTrue(vm.state.value.googleLinkError is AppError.Network)
        assertFalse(vm.state.value.googleBusy)
        assertTrue(vm.state.value.showGoogleLinkCard)

        accounts.googleLinkResult = Outcome.Success(Unit)
        vm.clearGoogleLinkError()
        vm.linkGoogle()
        advanceUntilIdle()

        assertNull(vm.state.value.googleLinkError)
        assertTrue(vm.state.value.googleLinked)
        assertTrue(vm.state.value.googleLinkNotice)
    }

    @Test
    fun `missing backend nonce stops before credential manager`() = runTest(dispatcher) {
        sessions.signIn(session(googleLinked = false))
        accounts.googleNonceResult = Outcome.Failure(
            AppError.Configuration(AppErrorRules.GOOGLE_SSO_DISABLED),
        )
        val vm = viewModel()
        advanceUntilIdle()

        vm.linkGoogle()
        advanceUntilIdle()

        assertTrue(gateway.nonces.isEmpty())
        assertFalse(vm.state.value.googleBusy)
        assertEquals(
            AppErrorRules.GOOGLE_SSO_DISABLED,
            (vm.state.value.googleLinkError as AppError.Configuration).debugDetail,
        )
    }

    @Test
    fun `a rejected link ends the dead session instead of offering a retry`() =
        runTest(dispatcher) {
            sessions.signIn(session(googleLinked = false))
            accounts.googleLinkResult = Outcome.Failure(AppError.Unauthorized("backend_401"))
            val vm = viewModel()
            advanceUntilIdle()

            vm.linkGoogle()
            advanceUntilIdle()

            assertTrue(vm.state.value.googleLinkError is AppError.Unauthorized)
            assertFalse(vm.state.value.googleBusy)
            // The gate observes no session and replaces the editor with Google sign-in.
            assertEquals(null, sessions.current())
            assertFalse(vm.state.value.isSignedIn)
        }

    @Test
    fun `a rejected profile check ends the editor session`() = runTest(dispatcher) {
        sessions.signIn(session(googleLinked = false))
        accounts.googleLinkedResult = Outcome.Failure(AppError.Unauthorized("backend_401"))
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(null, sessions.current())
        assertFalse(vm.state.value.isSignedIn)
    }

    @Test
    fun `a stale cached flag is corrected by the server`() = runTest(dispatcher) {
        // Local cache says "not linked", `/v1/me` says otherwise. The editor follows the server so it
        // does not keep offering a link that already exists.
        sessions.signIn(session(googleLinked = false))
        accounts.googleLinkedResult = Outcome.Success(true)

        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.googleLinked)
        assertFalse(vm.state.value.showGoogleLinkCard)
        assertTrue(sessions.googleLinkedOwners.contains("u_owner"))
    }

    @Test
    fun `gateway token flows through unchanged`() = runTest(dispatcher) {
        sessions.signIn(session(googleLinked = false))
        gateway.result = GoogleSignInResult.Success(GoogleIdToken("token-a"))
        accounts.googleNonceResult = Outcome.Success(GoogleNonce(nonce = "nonce-a"))
        val vm = viewModel()
        advanceUntilIdle()

        vm.linkGoogle()
        advanceUntilIdle()

        assertEquals(listOf("nonce-a"), gateway.nonces)
        assertTrue(accounts.calls.contains("googleLink:nonce-a"))
    }
}
