package com.pam.recap.ui.feature.transactions

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The English list copy must describe transactions, not the email that produced them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class TransactionsEnglishCopyTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `the no-match title names transactions instead of email`() {
        val title = context.getString(R.string.transactions_nomatch_title)

        assertEquals("No matching transactions", title)
        assertFalse(title.contains("email", ignoreCase = true))
    }
}
