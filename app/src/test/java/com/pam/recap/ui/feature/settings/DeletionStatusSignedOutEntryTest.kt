package com.pam.recap.ui.feature.settings

import android.content.Context
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.R
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.security.WrappedSecretStore
import com.pam.recap.data.security.DeletionReceiptStore
import com.pam.recap.domain.model.GoogleSignInResult
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.repository.BackendDeletionStatus
import com.pam.recap.domain.repository.BackendDeletionSync
import com.pam.recap.testing.FakeAccountRepository
import com.pam.recap.testing.FakeGoogleSignInGateway
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.testing.NoopBackendSessionRepository
import com.pam.recap.ui.feature.auth.AuthScreen
import com.pam.recap.ui.feature.auth.AuthViewModel
import com.pam.recap.ui.session.GateState
import com.pam.recap.ui.session.SessionGateViewModel
import com.pam.recap.ui.theme.PamTheme
import kotlin.time.Instant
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * R-08 signed-out re-entry: the sign-in screen may reopen the status of a deletion that revoked the
 * session, but only for the receipt whose owner is still the account that last used this install.
 * Account B using the device after A must leave A's receipt unreachable from the sign-in surface.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-mdpi")
class DeletionStatusSignedOutEntryTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ownerA = "u_owner_a"
    private val ownerB = "u_owner_b"
    private val now = Instant.fromEpochMilliseconds(1_780_000_000_000)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        prefs().edit().clear().commit()
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
        Dispatchers.resetMain()
    }

    // ---------------------------------------------------------------------------------------
    // Receipt provenance policy
    // ---------------------------------------------------------------------------------------

    @Test
    fun `signed-out status is offered for the account that last used the device`() {
        val store = store()
        store.save(ownerA, "receipt-a")
        store.markActiveOwner(ownerA)

        assertEquals("receipt-a", store.readSignedOut())
        assertEquals(ownerA, store.readLastOwner())
        assertEquals(ownerA, store.readActiveOwner())
    }

    @Test
    fun `account B using the device after A hides A's receipt from the sign-in screen`() {
        val store = store()
        store.save(ownerA, "receipt-a")
        store.markActiveOwner(ownerB)

        assertNull(store.readSignedOut())
        // Only the signed-out shortcut is withdrawn; A keeps the owner-keyed receipt for Settings.
        assertEquals("receipt-a", store.read(ownerA))
    }

    @Test
    fun `a receipt without recorded provenance is never offered after sign-out`() {
        val store = store()
        store.save(ownerA, "receipt-a")
        prefs().edit().remove("deletion_receipt_last_owner").commit()

        assertNull(store.readSignedOut())
    }

    @Test
    fun `provenance survives a restart so the owner can reopen the status later`() {
        store().apply {
            save(ownerA, "receipt-a")
            markActiveOwner(ownerA)
        }

        assertEquals("receipt-a", store().readSignedOut())
    }

    // ---------------------------------------------------------------------------------------
    // Status route
    // ---------------------------------------------------------------------------------------

    @Test
    fun `sign-in status route reads a PENDING receipt without a new deletion request`() = runTest {
        val store = store()
        store.save(ownerA, "receipt-a")
        store.markActiveOwner(ownerA)
        val backend = RecordingDeletionStatus("PENDING")

        val state = DeletionStatusViewModel(backend, store, SavedStateHandle()).state.value

        assertEquals("receipt-a", backend.lastReceipt)
        assertEquals("PENDING", state.state)
        assertEquals(R.string.deletion_status_pending, state.phase.titleRes)
        assertTrue("opening status must never call request()", backend.requests.isEmpty())
    }

    @Test
    fun `status route handed the 202 receipt still works after another account appeared`() = runTest {
        val store = store()
        val backend = RecordingDeletionStatus("COMPLETED")

        val state = DeletionStatusViewModel(
            backendDeletion = backend,
            receipts = store,
            savedStateHandle = SavedStateHandle(mapOf("receipt" to "receipt-from-202")),
        ).state.value

        assertEquals("receipt-from-202", backend.lastReceipt)
        assertEquals("COMPLETED", state.state)
        assertTrue("opening status must never call request()", backend.requests.isEmpty())
    }

    @Test
    fun `account B signing in after A cannot read A's receipt from the status route`() = runTest {
        val store = store()
        store.save(ownerA, "receipt-a")
        store.markActiveOwner(ownerB)
        val backend = RecordingDeletionStatus("PENDING")

        val state = DeletionStatusViewModel(backend, store, SavedStateHandle()).state.value

        assertEquals(AppError.NotFound("deletion_receipt"), state.error)
        assertEquals("", state.receipt)
        assertNull(backend.lastReceipt)
        assertTrue("a blocked receipt must not reach the backend", backend.requests.isEmpty())
    }

    // ---------------------------------------------------------------------------------------
    // Sign-in screen and session gate
    // ---------------------------------------------------------------------------------------

    @Test
    fun `sign-in screen opens the status for the eligible receipt`() {
        store().apply {
            save(ownerA, "receipt-a")
            markActiveOwner(ownerA)
        }
        var opened = false

        composeRule.setContent {
            PamTheme {
                AuthScreen(
                    onOpenDeletionStatus = { opened = true },
                    viewModel = authViewModel(store()),
                )
            }
        }

        composeRule.onNodeWithText(context().getString(R.string.auth_deletion_status_action))
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(opened)
    }

    @Test
    fun `sign-in screen hides the status after another account used the device`() {
        val store = store()
        store.save(ownerA, "receipt-a")
        store.markActiveOwner(ownerB)

        composeRule.setContent {
            PamTheme {
                AuthScreen(
                    onOpenDeletionStatus = {},
                    viewModel = authViewModel(store),
                )
            }
        }

        composeRule.onNodeWithText(context().getString(R.string.auth_deletion_status_action))
            .assertDoesNotExist()
    }

    @Test
    fun `the session gate records the account that uses the device`() = runTest {
        val store = store()
        store.save(ownerA, "receipt-a")

        val gate = SessionGateViewModel(
            sessions = FakeSessionRepository(session(ownerB)),
            backendSessions = NoopBackendSessionRepository(),
            deletionReceipts = store,
        )
        gate.state.first { it != GateState.Loading }

        assertEquals(ownerB, store.readActiveOwner())
        assertNull(store.readSignedOut())
    }

    @Test
    fun `the gate adopts a legacy receipt only when the owner-keyed copy matches`() = runTest {
        val store = store()
        store.save(ownerA, "receipt-a")
        // An install that predates provenance: the device pointer survives without its owner.
        prefs().edit().remove("deletion_receipt_last_owner").commit()
        assertNull(store.readSignedOut())

        SessionGateViewModel(
            sessions = FakeSessionRepository(session(ownerA)),
            backendSessions = NoopBackendSessionRepository(),
            deletionReceipts = store,
        ).state.first { it != GateState.Loading }

        assertEquals(ownerA, store.readLastOwner())
        assertEquals("receipt-a", store.readSignedOut())
    }

    @Test
    fun `the gate never adopts a legacy receipt for another account`() = runTest {
        val store = store()
        store.save(ownerA, "receipt-a")
        prefs().edit().remove("deletion_receipt_last_owner").commit()

        SessionGateViewModel(
            sessions = FakeSessionRepository(session(ownerB)),
            backendSessions = NoopBackendSessionRepository(),
            deletionReceipts = store,
        ).state.first { it != GateState.Loading }

        assertNull(store.readLastOwner())
        assertNull(store.readSignedOut())
    }

    @Test
    fun `a successful sign-in withdraws the previous signed-out status`() = runTest {
        val store = store()
        store.save(ownerA, "receipt-a")
        store.markActiveOwner(ownerA)
        val accounts = FakeAccountRepository(
            isBackendEnabled = true,
            googleSsoEnabled = true,
        ).apply { googleSignInResult = Outcome.Success(session(ownerB)) }
        val viewModel = AuthViewModel(accounts, FakeGoogleSignInGateway(), store)
        assertTrue(viewModel.state.value.hasSignedOutDeletionStatus)

        viewModel.continueWithGoogle()

        assertFalse(viewModel.state.first { !it.busy }.hasSignedOutDeletionStatus)
    }

    @Test
    fun `a cancelled sign-in restores the signed-out status`() = runTest {
        val store = store()
        store.save(ownerA, "receipt-a")
        store.markActiveOwner(ownerA)
        val gateway = FakeGoogleSignInGateway().apply { result = GoogleSignInResult.Cancelled }
        val viewModel = AuthViewModel(
            FakeAccountRepository(isBackendEnabled = true, googleSsoEnabled = true),
            gateway,
            store,
        )
        assertTrue(viewModel.state.value.hasSignedOutDeletionStatus)

        viewModel.continueWithGoogle()

        assertTrue(viewModel.state.first { !it.busy }.hasSignedOutDeletionStatus)
    }

    // ---------------------------------------------------------------------------------------
    // Fixtures
    // ---------------------------------------------------------------------------------------

    private fun prefs() =
        context().getSharedPreferences("pam_backend_session", Context.MODE_PRIVATE)

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun store(): DeletionReceiptStore = DeletionReceiptStore(context(), PassthroughStore())

    private fun session(ownerId: String): Session = Session(
        ownerId = ownerId,
        displayName = "Owner",
        mailboxLabel = "inbox",
        signedInAt = now,
        isDemo = false,
    )

    private fun authViewModel(receipts: DeletionReceiptStore): AuthViewModel = AuthViewModel(
        accounts = FakeAccountRepository(isBackendEnabled = true, googleSsoEnabled = true),
        googleSignIn = FakeGoogleSignInGateway(),
        receipts = receipts,
    )

    /** Reversible double; the device uses the Keystore-backed store. */
    private class PassthroughStore : WrappedSecretStore {
        override fun wrap(plainSecret: ByteArray): String =
            Base64.encodeToString(plainSecret, Base64.NO_WRAP)

        override fun unwrap(wrapped: String): ByteArray =
            Base64.decode(wrapped, Base64.NO_WRAP)
    }

    /** Records `request()` so the signed-out path can prove it never opens a new request. */
    private class RecordingDeletionStatus(private val state: String) : BackendDeletionSync {
        val requests = mutableListOf<String>()
        var lastReceipt: String? = null

        override suspend fun request(ownerId: String): Outcome<Int> {
            requests += ownerId
            return Outcome.Failure(AppError.Configuration("must_not_be_called"))
        }

        override suspend fun status(receipt: String): Outcome<BackendDeletionStatus> {
            lastReceipt = receipt
            return Outcome.Success(BackendDeletionStatus(state = state))
        }
    }
}
