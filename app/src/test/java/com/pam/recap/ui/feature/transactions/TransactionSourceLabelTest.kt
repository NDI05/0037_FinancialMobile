package com.pam.recap.ui.feature.transactions

import com.pam.recap.R
import com.pam.recap.domain.model.TransactionSource
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.ui.util.emailLabelRes
import com.pam.recap.ui.util.sourceLabelRes
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionSourceLabelTest {
    private val row = testTransaction("row").copy(bankId = "owner-bank", parserVersion = "")
    private val jago = BankOption("owner-bank", "Bank Jago", catalogId = "bank_jago")

    @Test
    fun `each imported row names its sender even with no selected bank`() {
        mapOf(
            "gmail-livin-v3" to R.string.source_email_mandiri,
            "livin-qris-payment/v1" to R.string.source_email_mandiri,
            "gmail-jago-v1" to R.string.source_email_jago,
            "gmail-bri-v1" to R.string.source_email_bri,
        ).forEach { (parser, expected) ->
            assertEquals(expected, row.copy(bankId = null, parserVersion = parser).sourceLabelRes())
        }
    }

    @Test
    fun `reassignment does not rewrite the original sender and manual stays manual`() {
        val email = row.copy(parserVersion = "gmail-bri-v1")
        assertEquals(R.string.source_email_bri, email.sourceLabelRes(jago))
        assertEquals(R.string.status_manual, email.copy(source = TransactionSource.MANUAL).sourceLabelRes(jago))
    }

    @Test
    fun `legacy fallback matches only the transaction bank even if archived`() {
        assertEquals(R.string.source_email_jago, row.sourceLabelRes(jago.copy(isActive = false)))
        assertEquals(R.string.detail_source_email, row.sourceLabelRes(jago.copy(id = "different")))
        assertEquals(R.string.detail_source_email, row.copy(bankId = null).sourceLabelRes(jago))
        assertEquals(R.string.detail_source_email, row.sourceLabelRes(BankOption("owner-bank", "Bank Jago")))
    }

    @Test
    fun `source filter uses selected catalog identity or stays generic`() {
        assertEquals(R.string.detail_source_email, emailLabelRes(null))
        assertEquals(R.string.source_email_jago, emailLabelRes(jago))
        assertEquals(R.string.source_email_mandiri, emailLabelRes(BankOption("a", "", catalogId = "bank_mandiri")))
        assertEquals(R.string.source_email_bri, emailLabelRes(BankOption("b", "", catalogId = "bank_bri")))
        assertEquals(R.string.source_email_bri, emailLabelRes(BankOption("c", "", stableCode = "BRI")))
        assertEquals(R.string.detail_source_email, emailLabelRes(BankOption("d", "Jago", catalogId = "bank_other")))
    }
}
