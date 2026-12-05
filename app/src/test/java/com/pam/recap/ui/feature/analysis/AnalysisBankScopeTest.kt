package com.pam.recap.ui.feature.analysis

import androidx.lifecycle.SavedStateHandle
import com.pam.recap.data.ai.AiPayloadBuilder
import com.pam.recap.core.money.Money
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.domain.model.Consent
import com.pam.recap.domain.model.ConsentDecision
import com.pam.recap.domain.model.ConsentPurpose
import com.pam.recap.domain.model.CoverageStatus
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.model.RawAnalysis
import com.pam.recap.domain.repository.AnalysisEngine
import com.pam.recap.domain.repository.AnalysisEngineConfiguration
import com.pam.recap.domain.repository.AnalysisRequest
import com.pam.recap.domain.repository.BankImportSupport
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.ServerAnalysis
import com.pam.recap.domain.repository.ServerAnalysisRepository
import com.pam.recap.domain.usecase.AnalysisValidator
import com.pam.recap.domain.usecase.ComputeMonthlySummaryUseCase
import com.pam.recap.domain.usecase.RequestAnalysisUseCase
import com.pam.recap.domain.usecase.ResolveInitialMonthUseCase
import com.pam.recap.testing.FakeAnalysisRepository
import com.pam.recap.testing.FakeConsentRepository
import com.pam.recap.testing.FakeGmailConnectionRepository
import com.pam.recap.testing.FakeImportRepository
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.testing.FakeSummaryRepository
import com.pam.recap.testing.FakeTransactionRepository
import com.pam.recap.testing.NoopBackendSummarySync
import com.pam.recap.testing.SequentialIdGenerator
import com.pam.recap.testing.fixedClock
import com.pam.recap.ui.feature.transactions.RecordingServerFinanceRepository
import com.pam.recap.ui.feature.transactions.testMonth
import com.pam.recap.ui.feature.transactions.testNow
import com.pam.recap.ui.feature.transactions.testSession
import com.pam.recap.ui.selection.ActiveBankStore
import kotlin.time.Instant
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * PM review 2026-12-03: Analisis used to call the all-bank summary and analysis. These tests pin
 * that the shared bank scope is forwarded to both endpoints, that an active scope never takes a
 * provisional all-bank snapshot, and that generation uses the same bank.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalysisBankScopeTest {

    private val mandiri = BankOption(
        id = "b_mandiri",
        displayName = "Mandiri",
        catalogId = "cat_mandiri",
        importSupport = BankImportSupport(manual = true, qris = true),
    )
    private val jago = BankOption(
        id = "b_jago",
        displayName = "Jago",
        catalogId = "cat_jago",
        importSupport = BankImportSupport(manual = true),
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a shared bank scope reaches the summary and the stored analysis`() = runTest {
        val finance = BankFinanceRepository(listOf(mandiri, jago))
        val analysis = RecordingAnalysisRepository()
        val store = ActiveBankStore().apply { select("u_owner", "b_jago", "Jago") }
        val vm = viewModel(finance, analysis, store)

        val state = withTimeout(5_000) {
            vm.state.first { it.bankId == "b_jago" && it.summary != null }
        }

        assertEquals("Jago", state.bankName)
        assertTrue(finance.summaryCalls.isNotEmpty())
        assertTrue(finance.summaryCalls.all { it.first == "b_jago" })
        assertTrue(analysis.latestCalls.isNotEmpty())
        assertTrue(analysis.latestCalls.all { it.first == "b_jago" })
        // No provisional all-bank summary was requested while the bank set was loading.
        assertNull(finance.summaryCalls.firstOrNull { it.first == null })
    }

    @Test
    fun `changing bank re-scopes the report and generation forwards the same bank`() = runTest {
        val finance = BankFinanceRepository(listOf(mandiri, jago))
        val analysis = RecordingAnalysisRepository()
        val vm = viewModel(finance, analysis)

        withTimeout(5_000) { vm.state.first { it.bankId == "b_mandiri" && it.summary != null } }

        vm.selectBank("b_jago")
        withTimeout(5_000) { vm.state.first { it.bankId == "b_jago" && it.summary != null } }

        assertEquals("b_jago", analysis.latestCalls.last().first)
        vm.generate()
        withTimeout(5_000) { analysis.generateCalls.first { it.first == "b_jago" } }

        assertEquals("b_jago", analysis.generateCalls.last().first)
        assertEquals(testMonth.id(), analysis.generateCalls.last().second)
    }

    private fun viewModel(
        finance: BankFinanceRepository,
        analysis: RecordingAnalysisRepository,
        store: ActiveBankStore = ActiveBankStore(),
    ): AnalysisViewModel {
        val transactions = FakeTransactionRepository(emptyList())
        val connections = FakeGmailConnectionRepository()
        val compute = ComputeMonthlySummaryUseCase(
            transactions = transactions,
            summaries = FakeSummaryRepository(),
            imports = FakeImportRepository(),
            gmailConnection = connections,
            clock = fixedClock(testNow),
        )
        val consents = FakeConsentRepository(
            listOf(
                Consent(
                    id = "consent-ai",
                    ownerId = "u_owner",
                    purpose = ConsentPurpose.AI_PROCESSING,
                    noticeVersion = "v1",
                    decision = ConsentDecision.GRANTED,
                    decidedAt = testNow,
                ),
            ),
        )
        return AnalysisViewModel(
            savedStateHandle = SavedStateHandle(mapOf("monthId" to testMonth.id())),
            sessions = FakeSessionRepository(testSession()),
            analyses = FakeAnalysisRepository(),
            consents = consents,
            computeSummary = compute,
            requestAnalysis = RequestAnalysisUseCase(
                computeSummary = compute,
                validator = AnalysisValidator(),
                consents = consents,
                analyses = FakeAnalysisRepository(),
                payloadSource = AiPayloadBuilder(),
                onDeviceEngine = StubEngine,
                remoteEngine = StubEngine,
                remoteConfiguration = object : AnalysisEngineConfiguration {
                    override val isConfigured = false
                },
                gmailConnection = connections,
                clock = fixedClock(testNow),
                idGenerator = SequentialIdGenerator("analysis"),
                backendSummary = NoopBackendSummarySync(),
            ),
            resolveInitialMonth = ResolveInitialMonthUseCase(transactions, fixedClock(testNow)),
            serverAnalysis = analysis,
            serverFinance = finance,
            clock = fixedClock(testNow),
            activeBank = store,
        )
    }

    private class BankFinanceRepository(
        private val bankList: List<BankOption>,
    ) : RecordingServerFinanceRepository() {
        val summaryCalls = mutableListOf<Pair<String?, String>>()

        override suspend fun banks(ownerId: String): Outcome<List<BankOption>> =
            Outcome.Success(bankList)

        override suspend fun summary(
            ownerId: String,
            month: JakartaMonth,
            bankId: String?,
        ): Outcome<MonthlySummary> {
            summaryCalls += bankId to month.id()
            return Outcome.Success(buildSummary(bankId ?: "all", month))
        }

        private fun buildSummary(bankLabel: String, month: JakartaMonth) = MonthlySummary(
            id = "summary-$bankLabel-${month.id()}",
            ownerId = "u_owner",
            month = month,
            mailboxLabel = null,
            grossInflow = Money(400_000),
            grossOutflow = Money(125_000),
            netCashFlow = Money(275_000),
            classifiedIncome = Money(400_000),
            classifiedExpense = Money(125_000),
            categoryTotals = emptyList(),
            uncategorizedCount = 0,
            manualEntryCount = 0,
            nonIdrExcludedCount = 0,
            transactionCount = 2,
            coverage = CoverageStatus.COMPLETE,
            inputRevision = 1,
            summaryVersion = MonthlySummary.SUMMARY_VERSION,
            generatedAt = Instant.parse("2026-11-30T00:00:00Z"),
        )
    }

    private class RecordingAnalysisRepository : ServerAnalysisRepository {
        override val isEnabled = true
        val latestCalls = mutableListOf<Pair<String?, String>>()
        val generateCalls = mutableListOf<Pair<String?, String>>()

        override suspend fun latest(ownerId: String, month: JakartaMonth): Outcome<ServerAnalysis?> =
            Outcome.Success(null)

        override suspend fun latest(
            ownerId: String,
            month: JakartaMonth,
            bankId: String?,
        ): Outcome<ServerAnalysis?> {
            latestCalls += bankId to month.id()
            return Outcome.Success(null)
        }

        override suspend fun generate(ownerId: String, month: JakartaMonth): Outcome<Unit> =
            Outcome.Success(Unit)

        override suspend fun generate(
            ownerId: String,
            month: JakartaMonth,
            bankId: String?,
            regenerate: Boolean,
        ): Outcome<Unit> {
            generateCalls += bankId to month.id()
            return Outcome.Success(Unit)
        }
    }

    private object StubEngine : AnalysisEngine {
        override val providerId: String = "stub"
        override val modelId: String = "stub"
        override suspend fun analyze(request: AnalysisRequest): Outcome<RawAnalysis> =
            Outcome.Failure(AppError.Configuration("unused"))
    }
}
