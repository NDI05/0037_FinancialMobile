package com.pam.recap.ui.feature.overview

import com.pam.recap.core.money.Money
import com.pam.recap.core.money.PercentChange
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.domain.model.CoverageStatus
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.repository.BankImportSupport
import com.pam.recap.domain.repository.BankOption
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FR-77/78/96/97: the Beranda card is built only from the owner's real bank and that bank's
 * `summary?bankId=` payload. No synthetic counts, no cross-bank total.
 */
class BankCardDataTest {

    private val month = JakartaMonth(2026, 11)
    private val generatedAt = Instant.parse("2026-11-30T02:15:20Z")

    @Test
    fun `card uses the selected bank summary for hero income net and count`() {
        val card = buildBankCard(
            bank = bank(id = "b_mandiri", name = "Mandiri"),
            month = month,
            summary = summary(outflow = 125_000, inflow = 400_000, net = 275_000, count = 7),
            previous = null,
        )

        assertEquals("b_mandiri", card.bankId)
        assertEquals("Mandiri", card.bankName)
        assertEquals(Money(125_000), card.expense)
        assertEquals(Money(400_000), card.income)
        assertEquals(Money(275_000), card.net)
        assertEquals(7, card.transactionCount)
        assertEquals("November 2026", card.periodLabel)
        assertNull(card.comparison)
    }

    @Test
    fun `comparison uses the prior expense of the same bank`() {
        val card = buildBankCard(
            bank = bank(),
            month = month,
            summary = summary(outflow = 120_000),
            previous = summary(outflow = 100_000),
        )

        assertEquals(Money(100_000), card.comparison?.previousExpense)
        assertTrue(card.comparison?.change is PercentChange.Value)
        assertEquals(0.2, (card.comparison?.change as PercentChange.Value).fraction, 0.0001)
    }

    @Test
    fun `a prior month without data is not a comparable denominator`() {
        val card = buildBankCard(
            bank = bank(),
            month = month,
            summary = summary(outflow = 120_000),
            previous = summary(outflow = 0, inflow = 0, net = 0, count = 0),
        )

        assertNull(card.comparison)
    }

    @Test
    fun `manual coverage is disclosed for a manual-only bank`() {
        val manualBank = bank(importSupport = BankImportSupport(manual = true))
        val card = buildBankCard(
            bank = manualBank,
            month = month,
            summary = summary(outflow = 80_000, count = 2, manual = 1),
            previous = null,
        )

        assertTrue(card.manualOnly)
        assertTrue(card.hasData)
    }

    @Test
    fun `a bank with reviewed import support is not labelled manual-only`() {
        val supported = bank(importSupport = BankImportSupport(manual = true, qris = true))
        val card = buildBankCard(
            bank = supported,
            month = month,
            summary = summary(outflow = 80_000, count = 2, manual = 0),
            previous = null,
        )

        assertFalse(card.manualOnly)
    }

    @Test
    fun `empty bank month keeps an explicit empty state`() {
        val card = buildBankCard(
            bank = bank(),
            month = month,
            summary = summary(outflow = 0, inflow = 0, net = 0, count = 0),
            previous = null,
        )

        assertFalse(card.hasData)
        assertFalse(card.manualOnly)
        assertNull(card.comparison)
    }

    @Test
    fun `legacy all-banks card carries no bank identity`() {
        val card = buildBankCard(
            bank = null,
            month = month,
            summary = summary(outflow = 10_000, count = 1),
            previous = null,
        )

        assertNull(card.bankId)
        assertNull(card.bankName)
    }

    private fun bank(
        id: String = "b_mandiri",
        name: String = "Mandiri",
        importSupport: BankImportSupport = BankImportSupport(manual = true, qris = true),
    ) = BankOption(
        id = id,
        displayName = name,
        stableCode = "MANDIRI",
        catalogId = "cat_mandiri",
        importSupport = importSupport,
    )

    private fun summary(
        outflow: Long = 100_000,
        inflow: Long = 200_000,
        net: Long = 100_000,
        count: Int = 3,
        manual: Int = 0,
    ) = MonthlySummary(
        id = "summary",
        ownerId = "u_owner",
        month = month,
        mailboxLabel = null,
        grossInflow = Money(inflow),
        grossOutflow = Money(outflow),
        netCashFlow = Money(net),
        classifiedIncome = Money(inflow),
        classifiedExpense = Money(outflow),
        categoryTotals = emptyList(),
        uncategorizedCount = 0,
        manualEntryCount = manual,
        nonIdrExcludedCount = 0,
        transactionCount = count,
        coverage = if (count == 0) CoverageStatus.EMPTY else CoverageStatus.COMPLETE,
        inputRevision = 1,
        summaryVersion = MonthlySummary.SUMMARY_VERSION,
        generatedAt = generatedAt,
    )
}
