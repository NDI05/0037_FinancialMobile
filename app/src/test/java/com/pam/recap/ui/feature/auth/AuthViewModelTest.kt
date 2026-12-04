package com.pam.recap.ui.feature.auth

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.GoogleIdToken
import com.pam.recap.domain.model.GoogleSignInResult
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.repository.GoogleSignInGateway
import com.pam.recap.testing.FakeAccountRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

/**
 * FR-72/FR-81/FR-82: the entry tabs share one Google button; the nonce is requested before the
 * Credential Manager call, cancellation is idle, and a backend refusal keeps the retry available.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val session = Session(
        ownerId = "u_owner",
        displayName = "Andhika",
        mailboxLabel = "andhika@example.test",
        signedInAt = Instant.parse("2026-12-03T07:00:00Z"),
        isDemo = false,
        needsOnboarding = true,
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
    fun `nonce is requested before the credential and the same nonce is exchanged`() = runTest {
        val accounts = FakeAccountRepository(googleSsoEnabled = true).apply {
            googleSignInResult = Outcome.Success(session)
        }
        val gateway = FakeGateway(GoogleSignInResult.Success(GoogleIdToken("id-token")))
        val vm = AuthViewModel(accounts, gateway)

        vm.continueWithGoogle()

        assertEquals(listOf("nonce-fake"), gateway.nonces)
        assertEquals(listOf("googleNonce", "googleSignIn:nonce-fake"), accounts.calls)
        assertFalse(vm.state.value.busy)
    }

    @Test
    fun `a cancelled google sheet is idle, not an error`() = runTest {
        val accounts = FakeAccountRepository(googleSsoEnabled = true)
        val vm = AuthViewModel(accounts, FakeGateway(GoogleSignInResult.Cancelled))

        vm.continueWithGoogle()

        assertFalse(vm.state.value.busy)
        assertEquals(null, vm.state.value.error)
        assertEquals(listOf("googleNonce"), accounts.calls)
    }

    @Test
    fun `a backend refusal is shown and the button is usable again`() = runTest {
        val accounts = FakeAccountRepository(googleSsoEnabled = true).apply {
            googleSignInResult = Outcome.Failure(AppError.Validation("google_invalid_token"))
        }
        val vm = AuthViewModel(accounts, FakeGateway(GoogleSignInResult.Success(GoogleIdToken("id-token"))))

        vm.continueWithGoogle()

        assertFalse(vm.state.value.busy)
        assertNotNull(vm.state.value.error)
    }

    @Test
    fun `a build without a client id has no live google button`() = runTest {
        val vm = AuthViewModel(
            FakeAccountRepository(googleSsoEnabled = false),
            FakeGateway(GoogleSignInResult.Cancelled, isAvailable = false),
        )

        assertFalse(vm.state.value.googleAvailable)
        vm.continueWithGoogle()
        assertEquals(null, vm.state.value.error)
    }

    private class FakeGateway(
        private val result: GoogleSignInResult,
        override val isAvailable: Boolean = true,
    ) : GoogleSignInGateway {
        val nonces = mutableListOf<String>()

        override suspend fun requestIdToken(nonce: String): GoogleSignInResult {
            nonces += nonce
            return result
        }
    }
}
