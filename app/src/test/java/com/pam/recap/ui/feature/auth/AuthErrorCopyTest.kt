package com.pam.recap.ui.feature.auth

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.R
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.ui.util.appErrorRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * FR-51/FR-53/FR-72/FR-81: every Google entry refusal needs an actionable message, and none of
 * them may send the user to the retired PAM password form. The check runs over the real string
 * resources so a future copy edit cannot silently reopen that dead end.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthErrorCopyTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val googleRefusals = listOf(
        AppError.Validation(AppErrorRules.GOOGLE_INVALID_TOKEN),
        AppError.Validation(AppErrorRules.GOOGLE_IDENTITY_NOT_LINKED),
        AppError.Validation(AppErrorRules.GOOGLE_IDENTITY_CONFLICT),
        AppError.Validation(AppErrorRules.GOOGLE_EMAIL_UNVERIFIED),
        AppError.Validation(AppErrorRules.GOOGLE_SIGN_IN_REJECTED),
        AppError.Validation(AppErrorRules.ACCOUNT_INACTIVE),
        AppError.Configuration(AppErrorRules.GOOGLE_SSO_DISABLED),
        AppError.Configuration(AppErrorRules.GOOGLE_PLAY_SERVICES_UNAVAILABLE),
    )

    @Test
    fun `no google refusal sends the user to a password form`() {
        googleRefusals.forEach { error ->
            val copy = context.getString(appErrorRes(error)).lowercase()

            assertFalse("$error still mentions a password: $copy", copy.contains("kata sandi"))
            assertFalse("$error still mentions a password: $copy", copy.contains("password"))
        }
    }

    @Test
    fun `each google refusal has its own copy`() {
        val ids = googleRefusals.map(::appErrorRes)

        assertEquals("each refusal must map to a distinct message", ids.size, ids.distinct().size)
    }

    @Test
    fun `play services copy asks for a google account instead of a password`() {
        val copy = context.getString(
            appErrorRes(
                AppError.Configuration(AppErrorRules.GOOGLE_PLAY_SERVICES_UNAVAILABLE),
            ),
        )

        assertTrue(copy, copy.contains("Google", ignoreCase = true))
        assertTrue(copy, copy.contains("akun", ignoreCase = true) || copy.contains("account", ignoreCase = true))
    }

    @Test
    fun `onboarding refusals explain the next action`() {
        val bank = context.getString(appErrorRes(AppError.Validation(AppErrorRules.ONBOARDING_BANK_REQUIRED)))
        val invalid = context.getString(appErrorRes(AppError.Validation(AppErrorRules.INVALID_BANK_SELECTION)))
        val conflict = context.getString(appErrorRes(AppError.Validation(AppErrorRules.ONBOARDING_CONFLICT)))

        assertTrue(bank, bank.contains("bank", ignoreCase = true))
        assertTrue(invalid, invalid.contains("bank", ignoreCase = true))
        assertTrue(
            conflict,
            conflict.contains("coba", ignoreCase = true) || conflict.contains("try", ignoreCase = true),
        )
        assertTrue(
            "a generic validation message would hide the next step",
            listOf(bank, invalid, conflict).none {
                it == context.getString(R.string.error_validation)
            },
        )
    }

    @Test
    fun `a dead session points back to Google, not to a mailbox`() {
        val copy = context.getString(appErrorRes(AppError.Unauthorized("backend_401")))

        assertTrue(copy, copy.contains("Google", ignoreCase = true))
        assertFalse(copy, copy.contains("kotak masuk", ignoreCase = true))
        assertFalse(copy, copy.contains("mailbox", ignoreCase = true))
    }
}
