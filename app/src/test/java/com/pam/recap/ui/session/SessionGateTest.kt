package com.pam.recap.ui.session

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.model.SessionProfile
import com.pam.recap.domain.repository.BackendSessionRepository
import com.pam.recap.testing.FakeSessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

/**
 * FR-01/FR-81/FR-82 gate: no session → Daftar/Masuk; an incomplete Google identity → bank
 * onboarding; a full session → Ringkasan. Gmail is optional and never blocks the gate.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionGateTest {

    private val now = Instant.parse("2026-03-01T02:00:00Z")
    private val session = Session(
        ownerId = "u_owner",
        displayName = "Andhika",
        mailboxLabel = "andhika@example.test",
        signedInAt = now,
        isDemo = false,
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
    fun `no session lands on sign in`() = runTest {
        val viewModel = SessionGateViewModel(FakeSessionRepository(null), offlineBackend())
        assertEquals(GateState.NeedsSignIn, viewModel.state.first { it != GateState.Loading })
    }

    @Test
    fun `a full session opens the recap without a gmail decision`() = runTest {
        val viewModel = SessionGateViewModel(FakeSessionRepository(session), offlineBackend())
        assertTrue(viewModel.state.first { it != GateState.Loading } is GateState.Ready)
    }

    @Test
    fun `an onboarding session lands on daftar`() = runTest {
        val onboarding = session.copy(needsOnboarding = true)
        val viewModel = SessionGateViewModel(FakeSessionRepository(onboarding), offlineBackend())
        assertTrue(viewModel.state.first { it != GateState.Loading } is GateState.NeedsOnboarding)
    }

    @Test
    fun `the server can complete a stale onboarding flag`() = runTest {
        val sessions = FakeSessionRepository(session.copy(needsOnboarding = true))
        val backend = onlineBackend(
            me = Outcome.Success(
                SessionProfile(
                    sessionScope = "full",
                    registrationRequired = false,
                    googleLinked = true,
                    bankCount = 2,
                    deletionInProgress = false,
                ),
            ),
        )
        val viewModel = SessionGateViewModel(sessions, backend)
        assertTrue(viewModel.state.first { it != GateState.Loading } is GateState.Ready)
        assertEquals(false, sessions.current()?.needsOnboarding)
    }

    @Test
    fun `the server can require onboarding even when the cache says full`() = runTest {
        val backend = onlineBackend(
            me = Outcome.Success(
                SessionProfile(
                    sessionScope = "onboarding",
                    registrationRequired = true,
                    googleLinked = true,
                    bankCount = 0,
                    deletionInProgress = false,
                ),
            ),
        )
        val viewModel = SessionGateViewModel(FakeSessionRepository(session), backend)
        assertTrue(viewModel.state.first { it != GateState.Loading } is GateState.NeedsOnboarding)
    }

    @Test
    fun `an onboarding sessionScope blocks a response with a missing flag`() = runTest {
        // The contract sends both fields; the scope alone must still keep a new identity on Daftar.
        val backend = onlineBackend(
            me = Outcome.Success(
                SessionProfile(
                    sessionScope = "onboarding",
                    registrationRequired = false,
                    googleLinked = true,
                    bankCount = 0,
                    deletionInProgress = false,
                ),
            ),
        )
        val sessions = FakeSessionRepository(session)
        val viewModel = SessionGateViewModel(sessions, backend)

        assertTrue(viewModel.state.first { it != GateState.Loading } is GateState.NeedsOnboarding)
        assertEquals(true, sessions.current()?.needsOnboarding)
    }

    @Test
    fun `a rejected session ends the local shell`() = runTest {
        val sessions = FakeSessionRepository(session)
        val backend = onlineBackend(me = Outcome.Failure(AppError.Unauthorized("backend_401")))
        val viewModel = SessionGateViewModel(sessions, backend)
        assertEquals(GateState.NeedsSignIn, viewModel.state.first { it != GateState.Loading })
        assertTrue(backend.expired)
        // The fake backend records expire() but does not own the local profile; the real adapter
        // signs the local session out from expire(). The gate state is the assertion here.
        assertEquals("u_owner", sessions.current()?.ownerId)
    }

    @Test
    fun `a transport failure keeps the cached session usable`() = runTest {
        val backend = onlineBackend(me = Outcome.Failure(AppError.Network("backend_unreachable")))
        val viewModel = SessionGateViewModel(FakeSessionRepository(session), backend)
        assertTrue(viewModel.state.first { it != GateState.Loading } is GateState.Ready)
    }

    @Test
    fun `a transport failure keeps the cached onboarding flag instead of guessing`() = runTest {
        val onboarding = session.copy(needsOnboarding = true)
        val viewModel = SessionGateViewModel(
            FakeSessionRepository(onboarding),
            onlineBackend(me = Outcome.Failure(AppError.Network("backend_503"))),
        )

        assertTrue(
            "a 503 must not auto-complete onboarding",
            viewModel.state.first { it != GateState.Loading } is GateState.NeedsOnboarding,
        )
    }

    @Test
    fun `a forbidden profile is a dead session, not a stuck Daftar`() = runTest {
        // /v1/me maps 403 to Unauthorized. Retrying Daftar on that token would loop forever, so
        // the gate must end the shell even when the cached flag says "onboarding".
        val sessions = FakeSessionRepository(session.copy(needsOnboarding = true))
        val backend = onlineBackend(me = Outcome.Failure(AppError.Unauthorized("backend_403")))
        val viewModel = SessionGateViewModel(sessions, backend)

        assertEquals(GateState.NeedsSignIn, viewModel.state.first { it != GateState.Loading })
        assertTrue(backend.expired)
    }

    @Test
    fun `signing in moves the gate from sign in to ready`() = runTest {
        val sessions = FakeSessionRepository(null)
        val viewModel = SessionGateViewModel(sessions, offlineBackend())
        assertEquals(GateState.NeedsSignIn, viewModel.state.first { it != GateState.Loading })

        sessions.signIn(session)

        assertTrue(viewModel.state.first { it is GateState.Ready } is GateState.Ready)
    }

    private fun offlineBackend(): BackendSessionRepository = FakeBackendSessions(isEnabled = false)

    private fun onlineBackend(me: Outcome<SessionProfile>): FakeBackendSessions =
        FakeBackendSessions(isEnabled = true, meResult = me)

    private class FakeBackendSessions(
        override val isEnabled: Boolean,
        private val meResult: Outcome<SessionProfile> = Outcome.Failure(AppError.Network("unset")),
    ) : BackendSessionRepository {
        var expired = false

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

        override fun expire() {
            expired = true
        }

        override suspend fun me(ownerId: String): Outcome<SessionProfile> = meResult
    }
}
