package com.pam.recap.ui.feature.settings

import android.content.Context
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.security.WrappedSecretStore
import com.pam.recap.data.gmail.FixtureGmailSource
import com.pam.recap.data.gmail.LivinTemplateRegistry
import com.pam.recap.data.security.DeletionReceiptStore
import com.pam.recap.domain.model.GmailConnection
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.repository.BackendDeletionStatus
import com.pam.recap.domain.repository.BackendDeletionSync
import com.pam.recap.domain.usecase.DisconnectGmailUseCase
import com.pam.recap.domain.usecase.SignOutUseCase
import com.pam.recap.testing.FakeAnalysisRepository
import com.pam.recap.testing.FakeAppPasswordVault
import com.pam.recap.testing.FakeConsentRepository
import com.pam.recap.testing.FakeDemoDataMaintenance
import com.pam.recap.testing.FakeGmailConnectionRepository
import com.pam.recap.testing.FakeImportRepository
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.testing.FakeSummaryRepository
import com.pam.recap.testing.FakeTransactionRepository
import com.pam.recap.testing.NoopBackendSessionRepository
import com.pam.recap.testing.fixedClock
import com.pam.recap.ui.theme.PamTheme
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * R-08 follow-up: Settings may re-open the last deletion receipt it already holds. The shortcut is
 * strictly read-only and strictly per-owner — a receipt saved by another account on the same device
 * must not light it up, because the device-wide "most recent" pointer is only released to the
 * signed-out surface when its owner is the account that last used the install. Settings must never
 * gate on either pointer.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "id-rID-w411dp-h891dp-xxhdpi")
class DeletionReceiptReentryTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val owner = "u_current"
    private val otherOwner = "u_other"
    private val now = Instant.fromEpochMilliseconds(1_780_000_000_000)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ---------------------------------------------------------------------------------------
    // Flag gating
    // ---------------------------------------------------------------------------------------

    @Test
    fun `flag is false without a store`() = runTest {
        assertFalse(settingsViewModel(receipts = null).awaitState().hasDeletionReceipt)
    }

    @Test
    fun `flag is false when no receipt is stored`() = runTest {
        val store = receiptStore()
        assertFalse(settingsViewModel(store).awaitState().hasDeletionReceipt)
    }

    @Test
    fun `flag is true when the current owner holds a receipt`() = runTest {
        val store = receiptStore()
        store.save(owner, "receipt-current-owner")
        assertTrue(settingsViewModel(store).awaitState().hasDeletionReceipt)
    }

    @Test
    fun `receipt held only by another owner keeps the flag false`() = runTest {
        val store = receiptStore()
        // readLast() would find this; the owner-keyed read must not.
        store.save(otherOwner, "receipt-other-owner")
        assertEquals("receipt-other-owner", store.readLast())

        assertFalse(settingsViewModel(store).awaitState().hasDeletionReceipt)
    }

    // ---------------------------------------------------------------------------------------
    // Screen wiring
    // ---------------------------------------------------------------------------------------

    @Test
    fun `card is hidden when there is no receipt`() {
        renderSettings(settingsViewModel(receiptStore()))

        composeRule.onNodeWithText("Hapus semua data").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Status penghapusan").assertDoesNotExist()
    }

    @Test
    fun `card is hidden when only another owner has a receipt`() {
        val store = receiptStore()
        store.save(otherOwner, "receipt-other-owner")
        renderSettings(settingsViewModel(store))

        composeRule.onNodeWithText("Hapus semua data").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Status penghapusan").assertDoesNotExist()
    }

    @Test
    fun `card is shown for the owning account and click opens the status screen`() {
        val store = receiptStore()
        store.save(owner, "receipt-current-owner")
        var openedFor: String? = null

        renderSettings(settingsViewModel(store), onOpenDeletionStatus = { openedFor = it })

        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Status penghapusan").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Status penghapusan").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Lihat status permintaan terakhir yang tersimpan di perangkat ini.",
        ).assertIsDisplayed()

        composeRule.onNodeWithText("Status penghapusan").performClick()
        composeRule.waitForIdle()
        assertEquals(owner, openedFor)
    }

    @Test
    fun `owner-scoped route with no receipt never falls back to another account`() = runTest {
        val store = receiptStore()
        store.save(otherOwner, "receipt-other-owner")

        val backend = RecordingDeletionStatus(state = "CANCELLED")
        val viewModel = DeletionStatusViewModel(
            backendDeletion = backend,
            receipts = store,
            savedStateHandle = SavedStateHandle(mapOf("ownerId" to owner)),
        )

        val state = viewModel.state.value
        assertEquals(AppError.NotFound("deletion_receipt"), state.error)
        assertFalse(state.loading)
        assertEquals(null, backend.lastReceipt)
        assertTrue("read-only path must never call request()", backend.requests.isEmpty())
    }

    @Test
    fun `owner-scoped status route reads that owner, not the last receipt on the device`() = runTest {
        val store = receiptStore()
        store.save(owner, "receipt-current-owner")
        store.save(otherOwner, "receipt-other-owner")
        assertEquals("receipt-other-owner", store.readLast())

        val backend = RecordingDeletionStatus(state = "CANCELLED")
        val viewModel = DeletionStatusViewModel(
            backendDeletion = backend,
            receipts = store,
            savedStateHandle = SavedStateHandle(mapOf("ownerId" to owner)),
        )

        val state = viewModel.state.value
        assertEquals("receipt-current-owner", state.receipt)
        assertEquals("receipt-current-owner", backend.lastReceipt)
        assertEquals("CANCELLED", state.state)
        assertTrue("read-only path must never call request()", backend.requests.isEmpty())
    }

    // ---------------------------------------------------------------------------------------
    // Status route fallback (202 / signed-out behaviour)
    // ---------------------------------------------------------------------------------------

    @Test
    fun `status route without an argument reads the stored receipt of the device owner`() = runTest {
        val store = receiptStore()
        store.save(owner, "receipt-stored-0001")
        // The sign-in surface only releases the receipt while its owner is the account that last
        // used this install; the late-202 route passes the token explicitly and is tested elsewhere.
        store.markActiveOwner(owner)
        val backend = RecordingDeletionStatus(state = "CANCELLED")

        // A signed-out re-entry has neither a receipt nor an owner in the route.
        val viewModel = DeletionStatusViewModel(
            backendDeletion = backend,
            receipts = store,
            savedStateHandle = SavedStateHandle(),
        )

        val state = viewModel.state.value
        assertEquals("receipt-stored-0001", state.receipt)
        assertEquals("CANCELLED", state.state)
        assertFalse(state.loading)
        assertTrue("read-only path must never call request()", backend.requests.isEmpty())
    }

    // ---------------------------------------------------------------------------------------
    // Fixtures
    // ---------------------------------------------------------------------------------------

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun receiptStore(): DeletionReceiptStore =
        DeletionReceiptStore(context(), PassthroughStore())

    private fun session(ownerId: String): Session = Session(
        ownerId = ownerId,
        displayName = "Owner",
        mailboxLabel = "inbox",
        signedInAt = now,
        isDemo = true,
    )

    private fun settingsViewModel(receipts: DeletionReceiptStore?): SettingsViewModel {
        val sessions = FakeSessionRepository(session(owner))
        val connections = FakeGmailConnectionRepository()
        val vault = FakeAppPasswordVault()
        val clock = fixedClock(now)
        val gmail = FixtureGmailSource(LivinTemplateRegistry())
        val transactions = FakeTransactionRepository()
        val summaries = FakeSummaryRepository()
        val analyses = FakeAnalysisRepository()
        val imports = FakeImportRepository()

        // Seed a connection row so the computed state is distinguishable from the flow's initial
        // placeholder; awaitState() waits on exactly that difference.
        runBlocking { connections.save(GmailConnection.disconnected(owner, now)) }

        return SettingsViewModel(
            sessions = sessions,
            connections = connections,
            consents = FakeConsentRepository(),
            disconnectGmail = DisconnectGmailUseCase(
                gmailSource = gmail,
                connections = connections,
                sessions = sessions,
                appPasswordVault = vault,
                clock = clock,
            ),
            signOut = SignOutUseCase(
                sessions = sessions,
                gmailSource = gmail,
                gmailConnection = connections,
                transactions = transactions,
                summaries = summaries,
                analyses = analyses,
                imports = imports,
                backendSessions = NoopBackendSessionRepository(),
                appPasswordVault = vault,
                clock = clock,
            ),
            demoData = FakeDemoDataMaintenance(fixedCount = 0),
            receipts = receipts,
        )
    }

    private suspend fun SettingsViewModel.awaitState(): SettingsUiState =
        withTimeout(10_000) { state.first { it.connection != null } }

    private fun renderSettings(
        viewModel: SettingsViewModel,
        onOpenDeletionStatus: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            PamTheme {
                SettingsScreen(
                    onOpenCategories = {},
                    onOpenDeletion = {},
                    onSignedOut = {},
                    onOpenDeletionStatus = onOpenDeletionStatus,
                    viewModel = viewModel,
                )
            }
        }
        composeRule.waitForIdle()
    }

    /** Reversible double; the device uses the Keystore-backed store. */
    private class PassthroughStore : WrappedSecretStore {
        override fun wrap(plainSecret: ByteArray): String =
            Base64.encodeToString(plainSecret, Base64.NO_WRAP)

        override fun unwrap(wrapped: String): ByteArray =
            Base64.decode(wrapped, Base64.NO_WRAP)
    }

    /** Records `request()` so the test can prove the re-entry path never opens a new request. */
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
