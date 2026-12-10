package com.pam.recap.data.widget

import com.pam.recap.domain.repository.BankOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * FR-101: the widget stores the reviewed stable key (`jago`), while Ringkasan and the summary API
 * address the owner bank row (`b_jago`). A tap must resolve one to the other, and an archived or
 * unknown bank must resolve to null so the screen keeps a valid scope.
 */
class WidgetBankResolverTest {

    private val mandiri = BankOption(id = "b_mandiri", displayName = "Mandiri", stableCode = "MANDIRI")
    private val jago = BankOption(id = "b_jago", displayName = "Jago", stableCode = "JAGO")
    private val banks = listOf(mandiri, jago)

    @Test
    fun `reviewed widget key resolves to the owner bank id`() {
        assertEquals("b_jago", resolveWidgetBankId("jago", banks))
        assertEquals("b_mandiri", resolveWidgetBankId("MANDIRI", banks))
    }

    @Test
    fun `an already resolved owner bank id still works`() {
        assertEquals("b_jago", resolveWidgetBankId("b_jago", banks))
    }

    @Test
    fun `display name is the fallback when the server omits stableCode`() {
        val bri = BankOption(id = "b_bri", displayName = "BRI")

        assertEquals("b_bri", resolveWidgetBankId("bri", listOf(bri)))
    }

    @Test
    fun `a saved Bank-prefixed display name still matches the widget key`() {
        val jagoBank = BankOption(id = "b_jago", displayName = "Bank Jago")
        val mandiriBank = BankOption(id = "b_mandiri", displayName = "bank mandiri")

        assertEquals("b_jago", resolveWidgetBankId("jago", listOf(jagoBank)))
        assertEquals("b_mandiri", resolveWidgetBankId("mandiri", listOf(mandiriBank)))
    }

    @Test
    fun `an archived or unknown bank resolves to null`() {
        assertNull(resolveWidgetBankId("b_archived", banks))
        assertNull(resolveWidgetBankId("", banks))
        assertNull(resolveWidgetBankId(null, banks))
    }
}
