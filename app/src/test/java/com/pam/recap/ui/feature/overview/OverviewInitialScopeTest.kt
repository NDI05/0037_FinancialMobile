package com.pam.recap.ui.feature.overview

import com.pam.recap.core.money.Money
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.domain.model.CoverageStatus
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.usecase.ComputeMonthlySummaryUseCase
import com.pam.recap.domain.usecase.ResolveInitialMonthUseCase
import com.pam.recap.testing.FakeGmailConnectionRepository
import com.pam.recap.testing.FakeImportRepository
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.testing.FakeSummaryRepository
import com.pam.recap.testing.FakeTransactionRepository
import com.pam.recap.testing.fixedClock
import com.pam.recap.ui.feature.transactions.RecordingServerFinanceRepository
import com.pam.recap.ui.feature.transactions.testMonth
import com.pam.recap.ui.feature.transactions.testNow
import com.pam.recap.ui.feature.transactions.testSession
import com.pam.recap.ui.selection.ActiveBankStore
import com.pam.recap.ui.selection.ActiveMonthStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

/**
 * FR-101: a widget carries one bank and its WIB month into Ringkasan. The scope must beat the
 * owner's previous selection and be published to the shared store so Transaksi/Analisis follow it;
 * an archived bank id must fall back safely instead of blanking the screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OverviewInitialScopeTest {

    private val mandiri = BankOption(id = "b_mandiri", displayName = "Mandiri", stableCode = "MANDIRI")
    private val jago = BankOption(id = "b_jago", displayName = "Jago", stableCode = "JAGO")

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `widget bank and month win over the previous scope`() = runTest {
        val bankStore = ActiveBankStore()
        val monthStore = ActiveMonthStore()
        val vm = viewModel(bankStore, monthStore)
        withTimeout(5_000) { vm.state.first { it.cards.size == 2 && it.summary != null } }

        val widgetMonth = testMonth.previous()
        // The widget stores the reviewed stable key, not the owner bank id.
        assertTrue(vm.applyInitialScope(monthId = widgetMonth.id(), bankId = "jago"))

        val state = withTimeout(5_000) {
            vm.state.first { it.selectedBankId == jago.id && it.month == widgetMonth }
        }
        assertEquals(jago.id, state.selectedBankId)
        assertEquals(widgetMonth, state.month)
        assertEquals(jago.id, bankStore.current("u_owner")?.bankId)
        assertEquals(widgetMonth, monthStore.current("u_owner"))
    }

    @Test
    fun `a widget scope seen before the cards waits instead of falling back`() = runTest {
        val bankStore = ActiveBankStore()
        val monthStore = ActiveMonthStore()
        val vm = viewModel(bankStore, monthStore)
        val widgetMonth = testMonth.previous()

        // The first state is the loading shell with no cards yet. Consuming the widget scope here
        // is the second half of the cold-tap bug: Jago is silently dropped and the first card
        // (Mandiri) wins. The view model must report "not applied" and let the screen retry.
        assertFalse(vm.applyInitialScope(monthId = widgetMonth.id(), bankId = "jago"))
        assertEquals(null, vm.state.value.selectedBankId)

        withTimeout(5_000) { vm.state.first { it.cards.size == 2 && it.summary != null } }

        assertTrue(vm.applyInitialScope(monthId = widgetMonth.id(), bankId = "jago"))
        val state = withTimeout(5_000) {
            vm.state.first { it.selectedBankId == jago.id && it.month == widgetMonth }
        }
        assertEquals(jago.id, state.selectedBankId)
        assertEquals(jago.id, bankStore.current("u_owner")?.bankId)
    }

    @Test
    fun `an out of window month is clamped and the bank still applies`() = runTest {
        val bankStore = ActiveBankStore()
        val vm = viewModel(bankStore, ActiveMonthStore())
        withTimeout(5_000) { vm.state.first { it.cards.size == 2 && it.summary != null } }

        val tooOld = generateSequence(testMonth) { it.previous() }.drop(24).first()
        val expected = vm.window().clamp(tooOld)
        assertNotEquals(tooOld, expected)

        assertTrue(vm.applyInitialScope(monthId = tooOld.id(), bankId = "jago"))

        assertEquals(jago.id, vm.state.value.selectedBankId)
        assertEquals(expected, vm.state.value.month)
    }

    @Test
    fun `an archived bank id keeps the resolved bank`() = runTest {
        val vm = viewModel(ActiveBankStore(), ActiveMonthStore())
        val initial = withTimeout(5_000) {
            vm.state.first { it.cards.size == 2 && it.summary != null }
        }

        assertTrue(vm.applyInitialScope(monthId = testMonth.id(), bankId = "b_archived"))

        assertEquals(initial.selectedBankId, vm.state.value.selectedBankId)
    }

    private fun viewModel(
        bankStore: ActiveBankStore,
        monthStore: ActiveMonthStore,
    ): OverviewViewModel {
        val transactions = FakeTransactionRepository(emptyList())
        val connections = FakeGmailConnectionRepository()
        val server = object : RecordingServerFinanceRepository() {
            override suspend fun banks(ownerId: String): Outcome<List<BankOption>> =
                Outcome.Success(listOf(mandiri, jago))

            override suspend fun summary(
                ownerId: String,
                month: JakartaMonth,
                bankId: String?,
            ): Outcome<MonthlySummary> = Outcome.Success(summary(month, bankId ?: "all"))
        }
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
            server = server,
            clock = fixedClock(testNow),
            activeMonth = monthStore,
            activeBank = bankStore,
        )
    }

    private fun summary(month: JakartaMonth, bankLabel: String) = MonthlySummary(
        id = "summary-$bankLabel-${month.id()}",
        ownerId = "u_owner",
        month = month,
        mailboxLabel = null,
        grossInflow = Money(0),
        grossOutflow = Money(125_000),
        netCashFlow = Money(-125_000),
        classifiedIncome = Money(0),
        classifiedExpense = Money(125_000),
        categoryTotals = emptyList(),
        uncategorizedCount = 0,
        manualEntryCount = 0,
        nonIdrExcludedCount = 0,
        transactionCount = 1,
        coverage = CoverageStatus.COMPLETE,
        inputRevision = 1,
        summaryVersion = MonthlySummary.SUMMARY_VERSION,
        generatedAt = Instant.parse("2026-11-30T00:00:00Z"),
    )
}
