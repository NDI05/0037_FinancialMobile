package com.pam.recap.ui.feature.auth

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.GoogleIdToken
import com.pam.recap.domain.model.GoogleSignInResult
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.model.SessionProfile
import com.pam.recap.domain.repository.BackendSessionRepository
import com.pam.recap.domain.repository.GoogleSignInGateway
import com.pam.recap.testing.FakeAccountRepository
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.ui.session.GateState
import com.pam.recap.ui.session.SessionGateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

/**
 * FR-72/FR-81/FR-82: the entry tabs share one Google button; the nonce is requested before the
 * Credential Manager call, cancellation is idle, and a backend refusal keeps the retry available.
 *
 * The routing matrix in this file is deliberately tab-aware on the input and tab-blind on the
 * output: both Daftar and Masuk must land on Daftar for a new backend identity and on Ringkasan
 * for an existing one, because only the server decides which one the identity is.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val now = Instant.parse("2026-12-03T07:00:00Z")

    private fun session(needsOnboarding: Boolean) = Session(
        ownerId = "u_owner",
        displayName = "Andhika",
        mailboxLabel = "andhika@example.test",
        signedInAt = now,
        isDemo = false,
        needsOnboarding = needsOnboarding,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `tabs switch without touching the session`() = runTest {
        val accounts = FakeAccountRepository(googleSsoEnabled = true)
        val vm = AuthViewModel(accounts, FakeGateway(GoogleSignInResult.Cancelled))

        vm.selectTab(AuthTab.DAFTAR)
        assertEquals(AuthTab.DAFTAR, vm.state.value.tab)
        vm.selectTab(AuthTab.MASUK)
        assertEquals(AuthTab.MASUK, vm.state.value.tab)
        assertTrue(accounts.calls.isEmpty())
    }

    @Test
    fun `both tabs route a brand-new identity to Daftar`() = runTest {
        AuthTab.entries.forEach { tab ->
            val gate = signInAndResolve(tab, newIdentity = true)

            assertTrue(
                "$tab must not bypass onboarding for a new identity",
                gate is GateState.NeedsOnboarding,
            )
        }
    }

    @Test
    fun `both tabs route an existing identity straight to Ringkasan`() = runTest {
        AuthTab.entries.forEach { tab ->
            val gate = signInAndResolve(tab, newIdentity = false)

            assertTrue(
                "$tab must not force onboarding on an existing identity",
                gate is GateState.Ready,
            )
        }
    }

    @Test
    fun `nonce is requested before the credential and the same nonce is exchanged`() = runTest {
        val accounts = FakeAccountRepository(googleSsoEnabled = true).apply {
            googleSignInResult = Outcome.Success(session(needsOnboarding = false))
        }
        val gateway = FakeGateway(GoogleSignInResult.Success(GoogleIdToken("id-token")))
        val vm = AuthViewModel(accounts, gateway)

        vm.continueWithGoogle()

        assertEquals(listOf("nonce-fake"), gateway.nonces)
        assertEquals(listOf("googleNonce", "googleSignIn:nonce-fake"), accounts.calls)
        assertFalse(vm.state.value.busy)
    }

    @Test
    fun `a cancelled google sheet is idle and can be retried`() = runTest {
        val gateway = FakeGateway(GoogleSignInResult.Cancelled)
        val accounts = FakeAccountRepository(googleSsoEnabled = true).apply {
            googleSignInResult = Outcome.Success(session(needsOnboarding = false))
        }
        val vm = AuthViewModel(accounts, gateway)

        vm.continueWithGoogle()
        assertFalse(vm.state.value.busy)
        assertNull(vm.state.value.error)

        gateway.result = GoogleSignInResult.Success(GoogleIdToken("id-token"))
        vm.continueWithGoogle()

        assertEquals(listOf("nonce-fake", "nonce-fake"), gateway.nonces)
        assertTrue(accounts.calls.contains("googleSignIn:nonce-fake"))
    }

    @Test
    fun `a nonce failure keeps the button live and never opens credential manager`() = runTest {
        val accounts = FakeAccountRepository(googleSsoEnabled = true).apply {
            googleNonceResult = Outcome.Failure(
                AppError.Configuration(AppErrorRules.GOOGLE_SSO_DISABLED),
            )
        }
        val gateway = FakeGateway(GoogleSignInResult.Success(GoogleIdToken("id-token")))
        val vm = AuthViewModel(accounts, gateway)

        vm.continueWithGoogle()

        assertTrue(gateway.nonces.isEmpty())
        assertFalse(vm.state.value.busy)
        assertEquals(
            AppErrorRules.GOOGLE_SSO_DISABLED,
            (vm.state.value.error as AppError.Configuration).debugDetail,
        )

        accounts.googleNonceResult = Outcome.Success(com.pam.recap.domain.model.GoogleNonce("n-2"))
        accounts.googleSignInResult = Outcome.Success(session(needsOnboarding = false))
        vm.continueWithGoogle()

        assertEquals(listOf("n-2"), gateway.nonces)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `credential manager unavailable is recoverable`() = runTest {
        val gateway = FakeGateway(
            GoogleSignInResult.Failure(
                AppError.Configuration(AppErrorRules.GOOGLE_PLAY_SERVICES_UNAVAILABLE),
            ),
            isAvailable = true,
        )
        val accounts = FakeAccountRepository(googleSsoEnabled = true).apply {
            googleSignInResult = Outcome.Success(session(needsOnboarding = false))
        }
        val vm = AuthViewModel(accounts, gateway)

        vm.continueWithGoogle()

        assertFalse(vm.state.value.busy)
        assertEquals(
            AppErrorRules.GOOGLE_PLAY_SERVICES_UNAVAILABLE,
            (vm.state.value.error as AppError.Configuration).debugDetail,
        )

        gateway.result = GoogleSignInResult.Success(GoogleIdToken("id-token"))
        vm.continueWithGoogle()

        assertNull(vm.state.value.error)
        assertTrue(accounts.calls.contains("googleSignIn:nonce-fake"))
    }

    @Test
    fun `every backend refusal leaves the screen idle and retryable`() = runTest {
        val refusals = listOf(
            AppError.Validation(AppErrorRules.GOOGLE_INVALID_TOKEN),
            AppError.Validation(AppErrorRules.ACCOUNT_INACTIVE),
            AppError.Validation(AppErrorRules.GOOGLE_EMAIL_UNVERIFIED),
            AppError.Validation(AppErrorRules.GOOGLE_SIGN_IN_REJECTED),
            AppError.Validation(AppErrorRules.GOOGLE_IDENTITY_NOT_LINKED),
            AppError.Validation(AppErrorRules.GOOGLE_IDENTITY_CONFLICT),
            AppError.Configuration(AppErrorRules.GOOGLE_SSO_DISABLED),
            AppError.RateLimited("rate_limited"),
        )
        val accounts = FakeAccountRepository(googleSsoEnabled = true).apply {
            googleSignInResult = Outcome.Success(session(needsOnboarding = false))
        }
        val vm = AuthViewModel(accounts, FakeGateway(GoogleSignInResult.Success(GoogleIdToken("id"))))

        refusals.forEach { refusal ->
            accounts.googleSignInResult = Outcome.Failure(refusal)
            vm.continueWithGoogle()

            assertFalse("busy must reset after $refusal", vm.state.value.busy)
            assertNotNull(vm.state.value.error)
        }

        // The final failure did not poison the button: one more tap succeeds.
        accounts.googleSignInResult = Outcome.Success(session(needsOnboarding = false))
        vm.continueWithGoogle()
        assertNull(vm.state.value.error)
        assertFalse(vm.state.value.busy)
    }

    @Test
    fun `a network drop during sign-in can be retried`() = runTest {
        val accounts = FakeAccountRepository(googleSsoEnabled = true).apply {
            googleSignInResult = Outcome.Failure(AppError.Network("backend_unreachable"))
        }
        val vm = AuthViewModel(accounts, FakeGateway(GoogleSignInResult.Success(GoogleIdToken("id"))))

        vm.continueWithGoogle()
        assertFalse(vm.state.value.busy)
        assertTrue(vm.state.value.error is AppError.Network)

        accounts.googleSignInResult = Outcome.Success(session(needsOnboarding = false))
        vm.continueWithGoogle()
        assertNull(vm.state.value.error)
    }

    @Test
    fun `a build without a client id has no live google button`() = runTest {
        val vm = AuthViewModel(
            FakeAccountRepository(googleSsoEnabled = false),
            FakeGateway(GoogleSignInResult.Cancelled, isAvailable = false),
        )

        assertFalse(vm.state.value.googleAvailable)
        vm.continueWithGoogle()
        assertNull(vm.state.value.error)
    }

    @Test
    fun `a build without a backend has no live google button`() = runTest {
        val vm = AuthViewModel(
            FakeAccountRepository(googleSsoEnabled = true, isBackendEnabled = false),
            FakeGateway(GoogleSignInResult.Success(GoogleIdToken("id"))),
        )

        assertFalse(vm.state.value.googleAvailable)
    }

    /** Signs in through the tab and resolves the real gate without a backend round trip. */
    private suspend fun signInAndResolve(tab: AuthTab, newIdentity: Boolean): GateState {
        val sessions = FakeSessionRepository()
        val accounts = FakeAccountRepository(googleSsoEnabled = true).apply {
            googleSignInResult = Outcome.Success(session(needsOnboarding = newIdentity))
            sessionStore = sessions
        }
        val vm = AuthViewModel(
            accounts,
            FakeGateway(GoogleSignInResult.Success(GoogleIdToken("id-token"))),
        )

        vm.selectTab(tab)
        vm.continueWithGoogle()
        assertEquals(tab, vm.state.value.tab)

        val gate = SessionGateViewModel(sessions, OfflineBackendSessions())
        return gate.state.first { it != GateState.Loading }
    }

    private class FakeGateway(
        var result: GoogleSignInResult,
        override val isAvailable: Boolean = true,
    ) : GoogleSignInGateway {
        val nonces = mutableListOf<String>()

        override suspend fun requestIdToken(nonce: String): GoogleSignInResult {
            nonces += nonce
            return result
        }
    }

    private class OfflineBackendSessions : BackendSessionRepository {
        override val isEnabled: Boolean = false

        override suspend fun register(
            email: String,
            password: String,
            displayName: String?,
        ): Outcome<Unit> = Outcome.Failure(AppError.Configuration("unused"))

        override suspend fun login(email: String, password: String): Outcome<Unit> =
            Outcome.Failure(AppError.Configuration("unused"))

        override suspend fun token(ownerId: String): Outcome<String> =
            Outcome.Failure(AppError.Configuration("unused"))

        override suspend fun revoke() = Unit

        override fun clear() = Unit

        override suspend fun me(ownerId: String): Outcome<SessionProfile> =
            Outcome.Failure(AppError.Configuration("unused"))
    }
}
