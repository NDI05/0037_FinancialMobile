package com.pam.recap.ui.feature.auth

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.R
import com.pam.recap.testing.FakeAccountRepository
import com.pam.recap.testing.FakeGoogleSignInGateway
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

/**
 * FR-51/FR-81: the only entry surface has one Google action and no PAM email/password form. The
 * Daftar/Masuk tab changes copy only; both tabs expose the identical single action, so the tab can
 * never decide where the identity lands (the server and the gate do).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-mdpi")
class AuthScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(gateway: FakeGoogleSignInGateway = FakeGoogleSignInGateway()) =
        AuthViewModel(
            FakeAccountRepository(isBackendEnabled = true, googleSsoEnabled = true),
            gateway,
        )

    @Test
    fun `entry surface has one google action and no editable fields`() {
        compose.setContent { PamTheme { AuthScreen(viewModel = viewModel()) } }

        compose.onNodeWithTag(AuthTestTags.GOOGLE_CONTINUE).assertIsDisplayed()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `both tabs expose the same single google action`() {
        compose.setContent { PamTheme { AuthScreen(viewModel = viewModel()) } }

        listOf(AuthTestTags.TAB_DAFTAR, AuthTestTags.TAB_MASUK).forEach { tab ->
            compose.onNodeWithTag(tab).performClick()
            compose.onNodeWithTag(AuthTestTags.GOOGLE_CONTINUE).assertIsDisplayed()
            compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        }
    }

    @Test
    fun `without a client id the action is a truthful notice, not a dead button`() {
        compose.setContent {
            PamTheme { AuthScreen(viewModel = viewModel(FakeGoogleSignInGateway(isAvailable = false))) }
        }

        compose.onNodeWithTag(AuthTestTags.GOOGLE_CONTINUE).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.auth_google_unavailable))
            .assertIsDisplayed()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }
}
