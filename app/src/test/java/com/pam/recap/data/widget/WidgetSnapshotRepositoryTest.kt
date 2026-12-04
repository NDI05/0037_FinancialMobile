package com.pam.recap.data.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.core.money.Money
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.time.ClockProvider
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.domain.model.Category
import com.pam.recap.domain.model.CategoryOrigin
import com.pam.recap.domain.model.CoverageStatus
import com.pam.recap.domain.model.Direction
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.model.ParseStatus
import com.pam.recap.domain.model.Transaction
import com.pam.recap.domain.model.TransactionSource
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.testing.FakeTransactionRepository
import com.pam.recap.ui.feature.transactions.RecordingServerFinanceRepository
import com.pam.recap.ui.widget.signedWidgetAmount
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetSnapshotRepositoryTest {

    private lateinit var context: Context
    private lateinit var store: WidgetSnapshotStore

    private val now = Instant.parse("2026-11-15T03:00:00Z")
    private val clock = object : ClockProvider {
        override fun now(): Instant = now
    }
    private val owner = "u_owner"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        store = WidgetSnapshotStore(context)
        store.clearAllForTest()
    }

    @Test
    fun `local totals feed the 2x2 net and the 4x2 comparison`() = runTest {
        val transactions = FakeTransactionRepository(
            listOf(
                row("cur-debit", Direction.DEBIT, 100_000, "2026-11-05T03:00:00Z"),
                row("cur-credit", Direction.CREDIT, 250_000, "2026-11-06T03:00:00Z"),
                row("prev-debit", Direction.DEBIT, 80_000, "2026-10-05T03:00:00Z"),
            ),
        )
        val repository = WidgetSnapshotRepository(
            sessions = FakeSessionRepository(),
            transactions = transactions,
            server = localServer(),
            clock = clock,
            store = store,
        )

        repository.refreshNow(owner)

        val snapshot = requireNotNull(store.read(WidgetBank.MANDIRI))
        assertEquals(owner, snapshot.ownerId)
        assertEquals("2026-11", snapshot.monthId)
        assertEquals(WidgetSnapshotStatus.AVAILABLE, snapshot.status)
        assertEquals(2, snapshot.transactionCount)
        assertEquals(250_000L, snapshot.grossInflowMinor)
        assertEquals(100_000L, snapshot.grossOutflowMinor)
        assertEquals(150_000L, snapshot.netCashFlowMinor)
        assertEquals(80_000L, snapshot.previousOutflowMinor)
    }

    @Test
    fun `a failed refresh keeps the confirmed amounts as offline`() = runTest {
        store.save(
            WidgetSnapshot(
                ownerId = owner,
                bank = WidgetBank.MANDIRI,
                monthId = "2026-11",
                transactionCount = 2,
                status = WidgetSnapshotStatus.AVAILABLE,
                updatedAtEpochMs = now.toEpochMilliseconds(),
                confirmed = true,
                grossInflowMinor = 250_000L,
                grossOutflowMinor = 100_000L,
                netCashFlowMinor = 150_000L,
                previousOutflowMinor = 80_000L,
            ),
        )
        val failing = object : RecordingServerFinanceRepository() {
            override suspend fun summary(
                ownerId: String,
                month: com.pam.recap.core.time.JakartaMonth,
            ): Outcome<com.pam.recap.domain.model.MonthlySummary> =
                Outcome.Failure(AppError.Network("offline"))
        }
        val repository = WidgetSnapshotRepository(
            sessions = FakeSessionRepository(),
            transactions = FakeTransactionRepository(),
            server = failing,
            clock = clock,
            store = store,
        )

        repository.refreshNow(owner)

        val snapshot = requireNotNull(store.read(WidgetBank.MANDIRI))
        assertEquals(WidgetSnapshotStatus.OFFLINE, snapshot.status)
        assertEquals(150_000L, snapshot.netCashFlowMinor)
        assertEquals(100_000L, snapshot.grossOutflowMinor)
        assertEquals(250_000L, snapshot.grossInflowMinor)
    }

    @Test
    fun `switching owner clears the previous owner aggregate`() {
        store.save(
            WidgetSnapshot(
                ownerId = owner,
                bank = WidgetBank.MANDIRI,
                monthId = "2026-11",
                transactionCount = 1,
                status = WidgetSnapshotStatus.AVAILABLE,
                updatedAtEpochMs = now.toEpochMilliseconds(),
                confirmed = true,
                grossInflowMinor = 0L,
                grossOutflowMinor = 10_000L,
                netCashFlowMinor = -10_000L,
            ),
        )

        WidgetSnapshotRepository(
            sessions = FakeSessionRepository(),
            transactions = FakeTransactionRepository(),
            server = localServer(),
            clock = clock,
            store = store,
        ).invalidateForSession("u_other")

        assertNull(store.read(WidgetBank.MANDIRI))
    }

    @Test
    fun `a zero net month is still available data`() = runTest {
        val repository = WidgetSnapshotRepository(
            sessions = FakeSessionRepository(),
            transactions = FakeTransactionRepository(
                listOf(
                    row("in", Direction.CREDIT, 100_000, "2026-11-05T03:00:00Z"),
                    row("out", Direction.DEBIT, 100_000, "2026-11-06T03:00:00Z"),
                ),
            ),
            server = localServer(),
            clock = clock,
            store = store,
        )

        repository.refreshNow(owner)

        val snapshot = requireNotNull(store.read(WidgetBank.MANDIRI))
        assertEquals(WidgetSnapshotStatus.AVAILABLE, snapshot.status)
        assertEquals(0L, snapshot.netCashFlowMinor)
    }

    @Test
    fun `a negative net month keeps its signed total`() = runTest {
        val repository = WidgetSnapshotRepository(
            sessions = FakeSessionRepository(),
            transactions = FakeTransactionRepository(
                listOf(row("out", Direction.DEBIT, 50_000, "2026-11-06T03:00:00Z")),
            ),
            server = localServer(),
            clock = clock,
            store = store,
        )

        repository.refreshNow(owner)

        assertEquals(-50_000L, requireNotNull(store.read(WidgetBank.MANDIRI)).netCashFlowMinor)
    }

    @Test
    fun `each widget bank keeps its own Ringkasan totals`() = runTest {
        store.saveWidgetBank(11, WidgetBank.MANDIRI)
        store.saveWidgetBank(12, WidgetBank.JAGO)
        val server = object : RecordingServerFinanceRepository() {
            override val isEnabled = true
            override suspend fun banks(
                ownerId: String,
            ): Outcome<List<com.pam.recap.domain.repository.BankOption>> = Outcome.Success(
                listOf(
                    com.pam.recap.domain.repository.BankOption(
                        id = "ub_mandiri",
                        displayName = "Mandiri",
                        stableCode = "mandiri",
                    ),
                    com.pam.recap.domain.repository.BankOption(
                        id = "ub_jago",
                        displayName = "Jago",
                        stableCode = "jago",
                    ),
                ),
            )
            override suspend fun summary(
                ownerId: String,
                month: com.pam.recap.core.time.JakartaMonth,
                bankId: String?,
            ): Outcome<com.pam.recap.domain.model.MonthlySummary> = Outcome.Success(
                when (bankId) {
                    "ub_jago" -> summaryFor(month, outflow = 1_310_500L, count = 9)
                    else -> summaryFor(month, outflow = 1_772_002L, count = 11)
                },
            )
        }
        val repository = WidgetSnapshotRepository(
            sessions = FakeSessionRepository(),
            transactions = FakeTransactionRepository(),
            server = server,
            clock = clock,
            store = store,
        )

        repository.refreshNow(owner)

        val mandiri = requireNotNull(store.read(WidgetBank.MANDIRI))
        val jago = requireNotNull(store.read(WidgetBank.JAGO))
        assertEquals(11, mandiri.transactionCount)
        assertEquals(-1_772_002L, mandiri.netCashFlowMinor)
        assertEquals(9, jago.transactionCount)
        assertEquals(-1_310_500L, jago.netCashFlowMinor)
        assertEquals(WidgetBank.MANDIRI, mandiri.bank)
        assertEquals(WidgetBank.JAGO, jago.bank)
    }

    @Test
    fun `bank choices survive the logout clear`() {
        store.saveWidgetBank(7, WidgetBank.JAGO)
        store.save(
            WidgetSnapshot(
                ownerId = owner,
                bank = WidgetBank.JAGO,
                monthId = "2026-11",
                transactionCount = 1,
                status = WidgetSnapshotStatus.AVAILABLE,
                updatedAtEpochMs = now.toEpochMilliseconds(),
                confirmed = true,
                grossInflowMinor = 0L,
                grossOutflowMinor = 10_000L,
                netCashFlowMinor = -10_000L,
            ),
        )

        WidgetSnapshotRepository(
            sessions = FakeSessionRepository(),
            transactions = FakeTransactionRepository(),
            server = localServer(),
            clock = clock,
            store = store,
        ).invalidateForSession(null)

        assertNull(store.read(WidgetBank.JAGO))
        assertEquals(WidgetBank.JAGO, store.widgetBank(7))
    }

    @Test
    fun `2x2 net formatting covers positive zero and negative`() {
        assertEquals("+Rp150.000", signedWidgetAmount(15_000_000))
        assertEquals("Rp0", signedWidgetAmount(0))
        assertEquals("−Rp25.000", signedWidgetAmount(-2_500_000))
    }

    /** Local mode: the server adapter is configured but disabled, so totals come from Room. */
    private fun localServer(): RecordingServerFinanceRepository =
        object : RecordingServerFinanceRepository() {
            override val isEnabled = false
        }

    private fun summaryFor(
        month: JakartaMonth,
        outflow: Long,
        count: Int,
    ): MonthlySummary = MonthlySummary(
        id = "sum_${month.id()}",
        ownerId = owner,
        month = month,
        mailboxLabel = null,
        grossInflow = Money(0),
        grossOutflow = Money(outflow),
        netCashFlow = Money(-outflow),
        classifiedIncome = Money(0),
        classifiedExpense = Money(outflow),
        categoryTotals = emptyList(),
        uncategorizedCount = 0,
        manualEntryCount = 0,
        nonIdrExcludedCount = 0,
        transactionCount = count,
        coverage = CoverageStatus.COMPLETE,
        inputRevision = 1,
        summaryVersion = "test",
        generatedAt = now,
    )

    private fun row(
        id: String,
        direction: Direction,
        minor: Long,
        eventAt: String,
    ): Transaction {
        val instant = Instant.parse(eventAt)
        return Transaction(
            id = id,
            ownerId = owner,
            direction = direction,
            source = TransactionSource.EMAIL,
            amount = Money(minor),
            currency = "IDR",
            eventAt = instant,
            receivedAt = null,
            description = "UJI WIDGET",
            merchantLabel = null,
            acquirer = null,
            status = ParseStatus.POSTED,
            fingerprint = id.padEnd(32, 'a'),
            parserVersion = "livin-v1",
            parserConfidence = 0.9f,
            category = Category.UNCATEGORIZED,
            categoryOrigin = CategoryOrigin.IMPORTED,
            categoryConfidence = null,
            categoryUpdatedAt = null,
            isInternalTransfer = false,
            linkedRefundOf = null,
            note = null,
            importJobId = null,
            revision = 1,
            createdAt = instant,
            updatedAt = instant,
        )
    }
}
