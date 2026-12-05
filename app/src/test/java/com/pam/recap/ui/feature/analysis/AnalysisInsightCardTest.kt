package com.pam.recap.ui.feature.analysis

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.pam.recap.core.money.IdrFormatter
import com.pam.recap.core.money.Money
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.domain.model.Analysis
import com.pam.recap.domain.model.AnalysisStatus
import com.pam.recap.domain.model.CoverageStatus
import com.pam.recap.domain.model.MetricKeys
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.model.Observation
import com.pam.recap.domain.model.ValidationOutcome
import com.pam.recap.ui.theme.PamTheme
import kotlin.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * FR-27 follow-up: the insight headline must state the metric it actually shows. "Pengeluaran bulan
 * ini" is the SRS gross outflow (the same metric the findings cite), not the classified subset used
 * by the category bars; the coverage chip is the visible bridge between the two scopes.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "id-rID-w411dp-h891dp-xxhdpi")
class AnalysisInsightCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val month = JakartaMonth.of(Instant.parse("2026-11-19T02:15:20Z"))
    private val now = Instant.parse("2026-11-19T05:00:00Z")

    private fun analysis() = Analysis(
        id = "analysis-1",
        ownerId = "u_owner",
        monthId = month.id(),
        summaryId = "summary-1",
        inputRevision = 4,
        consentId = "consent-1",
        providerId = "fake",
        modelId = "fake-v1",
        promptVersion = "analysis-v1",
        observations = listOf(
            Observation("Pengeluaran terbesar ada di makan.", listOf(MetricKeys.GROSS_OUTFLOW)),
        ),
        suggestions = emptyList(),
        limitations = emptyList(),
        status = AnalysisStatus.AVAILABLE,
        validation = ValidationOutcome.valid(0, now),
        usage = null,
        createdAt = now,
    )

    private fun summary(uncategorized: Int): MonthlySummary = MonthlySummary.empty(
        ownerId = "u_owner",
        month = month,
        mailboxLabel = "mailbox@example.test",
        coverage = CoverageStatus.COMPLETE,
        inputRevision = 4,
        generatedAt = now,
    ).copy(
        grossOutflow = Money(1_000_000),
        classifiedExpense = Money(400_000),
        transactionCount = 11,
        uncategorizedCount = uncategorized,
    )

    private fun setCard(summary: MonthlySummary) {
        composeRule.setContent {
            PamTheme {
                InsightCard(summary = summary, analysis = analysis())
            }
        }
    }

    @Test
    fun `the headline shows gross outflow, not the classified subset`() {
        setCard(summary(uncategorized = 9))

        composeRule.onNodeWithText(IdrFormatter.format(Money(1_000_000))).assertIsDisplayed()
        composeRule.onAllNodesWithText(IdrFormatter.format(Money(400_000))).assertCountEquals(0)
        composeRule.onNodeWithText("Pengeluaran bulan ini").assertIsDisplayed()
    }

    @Test
    fun `an incomplete category coverage is disclosed without another amount`() {
        setCard(summary(uncategorized = 9))

        composeRule.onNodeWithText("9 dari 11 transaksi belum terkategori").assertIsDisplayed()
    }

    @Test
    fun `a fully categorized month renders no coverage chip`() {
        setCard(summary(uncategorized = 0))

        composeRule.onAllNodesWithText("0 dari 11 transaksi belum terkategori").assertCountEquals(0)
        composeRule.onNodeWithText("Pengeluaran bulan ini").assertIsDisplayed()
    }
}
