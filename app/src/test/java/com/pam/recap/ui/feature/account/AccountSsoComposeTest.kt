package com.pam.recap.ui.feature.account

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.R
import com.pam.recap.domain.model.Session
import com.pam.recap.testing.FakeAccountRepository
import com.pam.recap.testing.FakeGoogleSignInGateway
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.ui.theme.PamTheme
import kotlin.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * FR-51/FR-83: "Akun" is the signed-in editor reached from Pengaturan. The retired PAM
 * email/password form must not exist here — the zero editable text fields assertion is the
 * regression that keeps a password door from quietly returning. Copy is resolved through
 * `R.string.*` so the test is locale-safe.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-mdpi")
class AccountSsoComposeTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun text(id: Int): String = context.getString(id)

    private fun session(googleLinked: Boolean) = Session(
        ownerId = "u_owner",
        displayName = "Andhika",
        mailboxLabel = "andhika@example.com",
        signedInAt = Instant.parse("2026-11-24T07:00:00Z"),
        isDemo = false,
        googleLinked = googleLinked,
    )

    private fun viewModel(
        session: Session?,
        accounts: FakeAccountRepository = FakeAccountRepository(
            isBackendEnabled = true,
            googleSsoEnabled = true,
        ),
        gateway: FakeGoogleSignInGateway = FakeGoogleSignInGateway(),
    ): AccountViewModel {
        val sessions = FakeSessionRepository(session)
        accounts.sessionStore = sessions
        return AccountViewModel(accounts, sessions, gateway)
    }

    @Test
    fun `signed-in editor has no password form and no editable field`() {
        compose.setContent {
            PamTheme {
                AccountScreen(
                    onBack = {},
                    viewModel = viewModel(session(googleLinked = true)),
                )
            }
        }

        compose.onNodeWithText(text(R.string.account_signed_in_headline)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.account_google_linked_title)).assertIsDisplayed()
        compose.onNodeWithTag(AccountTestTags.GMAIL_MANAGE).assertIsDisplayed()
        // Regression: the retired email/password form must not reappear on this screen.
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose.onNodeWithText(text(R.string.account_google_link_action)).assertDoesNotExist()
    }

    @Test
    fun `unlinked account offers the google link action`() {
        compose.setContent {
            PamTheme {
                AccountScreen(
                    onBack = {},
                    viewModel = viewModel(session(googleLinked = false)),
                )
            }
        }

        compose.onNodeWithTag(AccountTestTags.GOOGLE_LINK).assertIsDisplayed()
        // Linking Google is the only identity action; it does not bring back a password form.
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `google link is absent without a configured client id`() {
        compose.setContent {
            PamTheme {
                AccountScreen(
                    onBack = {},
                    viewModel = viewModel(
                        session = session(googleLinked = false),
                        gateway = FakeGoogleSignInGateway(isAvailable = false),
                    ),
                )
            }
        }

        compose.onNodeWithTag(AccountTestTags.GOOGLE_LINK).assertDoesNotExist()
        compose.onNodeWithTag(AccountTestTags.GMAIL_MANAGE).assertIsDisplayed()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `a signed-out editor shows a neutral notice instead of a form`() {
        compose.setContent {
            PamTheme {
                AccountScreen(onBack = {}, viewModel = viewModel(session = null))
            }
        }

        compose.onNodeWithText(text(R.string.account_session_expired)).assertIsDisplayed()
        compose.onNodeWithTag(AccountTestTags.GMAIL_MANAGE).assertDoesNotExist()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }
}
