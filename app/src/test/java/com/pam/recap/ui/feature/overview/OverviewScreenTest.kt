package com.pam.recap.ui.feature.overview

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.R
import com.pam.recap.domain.model.Direction
import com.pam.recap.domain.model.Transaction
import com.pam.recap.domain.usecase.ComputeMonthlySummaryUseCase
import com.pam.recap.domain.usecase.ResolveInitialMonthUseCase
import com.pam.recap.testing.FakeGmailConnectionRepository
import com.pam.recap.testing.FakeImportRepository
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.testing.FakeSummaryRepository
import com.pam.recap.testing.FakeTransactionRepository
import com.pam.recap.testing.fixedClock
import com.pam.recap.ui.feature.transactions.testMonth
import com.pam.recap.ui.feature.transactions.testNow
import com.pam.recap.ui.feature.transactions.testSession
import com.pam.recap.ui.feature.transactions.testTransaction
import com.pam.recap.ui.theme.PamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * FR-77/78/32: the gross expense/income figures on Ringkasan must open the rows that actually form
 * those totals. Offline mode has no bank identity, so the drill-down carries no bank filter.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "id-rID-w411dp-h891dp-xxhdpi")
class OverviewScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun rows(): List<Transaction> = listOf(testTransaction("tx_credit"), testTransaction("tx_debit"))

    private fun viewModel(): OverviewViewModel {
        val transactions = FakeTransactionRepository(rows())
        val connections = FakeGmailConnectionRepository()
        return OverviewViewModel(
            sessions = FakeSessionRepository(testSession()),
            transactions = transactions,
            connections = connections,
            computeSummary = ComputeMonthlySummaryUseCase(
                transactions = transactions,
                summaries = FakeSummaryRepository(),
                imports = FakeImportRepository(),
                gmailConnection = connections,
                clock = fixedClock(testNow),
            ),
            resolveInitialMonth = ResolveInitialMonthUseCase(transactions, fixedClock(testNow)),
        )
    }

    private class Opened {
        var category: String? = "unset"
        var month: String? = null
        var direction: Direction? = null
        var bankId: String? = "unset"
    }

    private fun render(): Opened {
        val opened = Opened()
        val viewModel = viewModel()
        composeRule.setContent {
            PamTheme {
                OverviewScreen(
                    onOpenTransactions = { category, month, direction, bankId ->
                        opened.category = category
                        opened.month = month
                        opened.direction = direction
                        opened.bankId = bankId
                    },
                    onOpenTransaction = {},
                    viewModel = viewModel,
                )
            }
        }
        composeRule.waitUntil(10_000) { viewModel.state.value.summary != null }
        composeRule.waitForIdle()
        return opened
    }

    @Test
    fun `the gross income figure opens the credit rows of the displayed month`() {
        val opened = render()
        val label = ApplicationProvider.getApplicationContext<Context>()
            .getString(R.string.overview_income_gross)

        composeRule.onNodeWithText(label).performClick()
        composeRule.waitForIdle()

        assertEquals(Direction.CREDIT, opened.direction)
        assertEquals(testMonth.id(), opened.month)
        assertNull(opened.category)
        assertNull(opened.bankId)
    }

    @Test
    fun `the gross expense figure opens the debit rows of the displayed month`() {
        val opened = render()
        val label = ApplicationProvider.getApplicationContext<Context>()
            .getString(R.string.overview_expense_gross)

        composeRule.onNodeWithText(label).performClick()
        composeRule.waitForIdle()

        assertEquals(Direction.DEBIT, opened.direction)
        assertEquals(testMonth.id(), opened.month)
        assertNull(opened.category)
        assertNull(opened.bankId)
    }
}
