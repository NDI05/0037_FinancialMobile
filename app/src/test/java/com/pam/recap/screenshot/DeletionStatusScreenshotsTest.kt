package com.pam.recap.screenshot

import android.content.Context
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.security.WrappedSecretStore
import com.pam.recap.data.security.DeletionReceiptStore
import com.pam.recap.domain.repository.BackendDeletionStatus
import com.pam.recap.domain.repository.BackendDeletionSync
import com.pam.recap.ui.feature.settings.DeletionStatusScreen
import com.pam.recap.ui.feature.settings.DeletionStatusViewModel
import com.pam.recap.ui.theme.PamTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * R-08 regression on the real status screen: the CANCELLED receipt must render its own label and
 * body instead of the PENDING "Sedang diproses" copy. The backend host is not involved — the view
 * model reads a fixed receipt through an in-memory [BackendDeletionSync] double, so no real request
 * or account data is touched. Each state also leaves a PNG under `app/build/screenshots/` for
 * review; those images are build output and stay out of Git.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "id-rID-w411dp-h891dp-xxhdpi")
class DeletionStatusScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val dispatcher = UnconfinedTestDispatcher()
    private val receipt = "receipt-canary-0001"

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `pending keeps the processing copy`() {
        render("PENDING", "10-deletion-status-pending")

        composeRule.onNodeWithText("Sedang diproses").assertIsDisplayed()
        composeRule.onNodeWithText("Data aktif sudah diblokir", substring = true).assertIsDisplayed()
    }

    @Test
    fun `completed keeps the finished copy`() {
        render("COMPLETED", "11-deletion-status-completed")

        composeRule.onNodeWithText("Penghapusan selesai").assertIsDisplayed()
        composeRule.onNodeWithText("Data aktif sudah dihapus", substring = true).assertIsDisplayed()
    }

    @Test
    fun `cancelled shows the withdrawn copy and never claims processing`() {
        render("CANCELLED", "12-deletion-status-cancelled")

        composeRule.onNodeWithText("Penghapusan dibatalkan").assertIsDisplayed()
        composeRule.onNodeWithText("Permintaan penghapusan ditarik", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Akun dan data tetap aktif", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("ajukan permintaan baru", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Sedang diproses").assertDoesNotExist()
        composeRule.onNodeWithText("Penghapusan selesai").assertDoesNotExist()
    }

    private fun render(state: String, screenshot: String) {
        val context: Context = ApplicationProvider.getApplicationContext()
        val receipts = DeletionReceiptStore(context, PassthroughStore())
        val viewModel = DeletionStatusViewModel(
            backendDeletion = FixedDeletionSync(state),
            receipts = receipts,
            savedStateHandle = SavedStateHandle(mapOf("receipt" to receipt)),
        )

        composeRule.setContent {
            PamTheme {
                DeletionStatusScreen(onBackToSignIn = {}, viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/deletion-status/$screenshot.png")
    }

    private class FixedDeletionSync(private val state: String) : BackendDeletionSync {
        override suspend fun request(ownerId: String): Outcome<Int> =
            Outcome.Failure(AppError.Configuration("backend_not_configured"))

        override suspend fun status(receipt: String): Outcome<BackendDeletionStatus> =
            Outcome.Success(BackendDeletionStatus(state = state))
    }

    /** Reversible test double; the device uses the Keystore-backed store. */
    private class PassthroughStore : WrappedSecretStore {
        override fun wrap(plainSecret: ByteArray): String =
            Base64.encodeToString(plainSecret, Base64.NO_WRAP)

        override fun unwrap(wrapped: String): ByteArray =
            Base64.decode(wrapped, Base64.NO_WRAP)
    }
}
