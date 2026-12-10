package com.pam.recap.ui.feature.transactions

import androidx.lifecycle.SavedStateHandle
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.core.time.RetentionWindow
import com.pam.recap.domain.model.Transaction
import com.pam.recap.domain.repository.ServerTransactionPage
import com.pam.recap.domain.usecase.ResolveInitialMonthUseCase
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.testing.FakeTransactionRepository
import com.pam.recap.testing.fixedClock
import com.pam.recap.ui.util.PamDateFormat
import java.time.LocalDate
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * FR-27 day filter. The day is a server-side predicate: it must reach the query, must be part of
 * the cursor's scope, and a day change must restart at page one. The legacy/Room path keeps its
 * in-memory behaviour because it never talks to the server.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsDayFilterTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val today: LocalDate = LocalDate.of(2026, 11, 19)
    private val dayNineteen: LocalDate = LocalDate.of(2026, 11, 19)
    private val dayEighteen: LocalDate = LocalDate.of(2026, 11, 18)

    private fun viewModel(
        server: RecordingServerFinanceRepository? = null,
        month: JakartaMonth = testMonth,
        rows: List<Transaction> = emptyList(),
    ) = TransactionsViewModel(
        savedStateHandle = SavedStateHandle(mapOf("monthId" to month.id())),
        sessions = FakeSessionRepository(testSession()),
        transactions = FakeTransactionRepository(rows),
        resolveInitialMonth = ResolveInitialMonthUseCase(
            transactions = FakeTransactionRepository(rows),
            clock = fixedClock(testNow),
        ),
        clock = fixedClock(testNow),
        server = server,
    )

    private fun paged(rows: List<Transaction>, cursor: String?): Outcome<ServerTransactionPage> = when (cursor) {
        null -> Outcome.Success(
            ServerTransactionPage(
                rows.take(TRANSACTIONS_PAGE_SIZE),
                nextCursor = if (rows.size > TRANSACTIONS_PAGE_SIZE) "c1" else null,
            ),
        )
        "c1" -> Outcome.Success(ServerTransactionPage(rows.drop(TRANSACTIONS_PAGE_SIZE), nextCursor = null))
        else -> Outcome.Failure(com.pam.recap.core.result.AppError.NotFound("cursor"))
    }

    private fun dayOf(transaction: Transaction): LocalDate =
        PamDateFormat.localDateTime(transaction.eventAt).toLocalDate()

    @Test
    fun `a day is sent to the server and a day spread across pages stays complete without duplicates`() = runTest {
        // 60 rows on one WIB day: more than one server page, so completeness is observable.
        val sameDay = (0 until 60).map { testTransaction("tx_%03d".format(it)) }
        val server = RecordingServerFinanceRepository()
        server.pageProvider = { call ->
            val scoped = if (call.day == null) sameDay else sameDay.filter { dayOf(it) == call.day }
            paged(scoped, call.cursor)
        }
        val vm = viewModel(server)
        vm.state.first { it.items.size == 50 && it.hasMore }

        vm.selectDay(dayNineteen)
        val firstPage = vm.state.first {
            it.selectedDay == dayNineteen && it.items.size == 50 && !it.isRefreshing
        }
        assertEquals(dayNineteen, server.searchCalls.last().day)
        assertEquals(null, server.searchCalls.last().cursor)
        assertTrue(firstPage.hasMore)

        vm.loadMore()
        val all = vm.state.first { it.items.size == 60 && !it.hasMore }

        assertEquals(60, all.items.map { it.id }.toSet().size)
        assertEquals(60, all.items.size)
        // The second page carried the day and never reused the month's unfiltered cursor.
        assertEquals(
            listOf(null, "c1"),
            server.searchCalls.filter { it.day == dayNineteen }.map { it.cursor },
        )
        assertEquals(
            TRANSACTIONS_PAGE_SIZE,
            server.searchCalls.last().limit,
        )
    }

    @Test
    fun `changing the day drops the previous cursor and starts from page one`() = runTest {
        val dayNineteenRows = (0 until 60).map { testTransaction("tx19_%03d".format(it)) }
        val dayEighteenRows = (0 until 3).map { index ->
            testTransaction("tx18_$index").copy(eventAt = Instant.parse("2026-11-18T03:00:00Z"))
        }
        val allRows = dayNineteenRows + dayEighteenRows
        val server = RecordingServerFinanceRepository()
        server.pageProvider = { call ->
            val scoped = if (call.day == null) allRows else allRows.filter { dayOf(it) == call.day }
            paged(scoped, call.cursor)
        }
        val vm = viewModel(server)
        vm.state.first { it.items.size == 50 && it.hasMore }

        vm.selectDay(dayNineteen)
        vm.state.first { it.selectedDay == dayNineteen && it.items.size == 50 && !it.isRefreshing }
        vm.loadMore()
        vm.state.first { it.selectedDay == dayNineteen && it.items.size == 60 }

        vm.selectDay(dayEighteen)
        val switched = vm.state.first {
            it.selectedDay == dayEighteen && it.items.size == 3 && !it.isRefreshing
        }

        assertEquals(dayEighteen, server.searchCalls.last().day)
        assertEquals(null, server.searchCalls.last().cursor)
        assertFalse(switched.hasMore)
        assertEquals(listOf("tx18_0", "tx18_1", "tx18_2"), switched.items.map { it.id })
    }

    @Test
    fun `changing the month clears a day that belongs to the old month`() = runTest {
        val server = RecordingServerFinanceRepository()
        server.pageProvider = { call ->
            paged(
                if (call.day == null) {
                    listOf(testTransaction("tx_nov"))
                } else {
                    listOf(testTransaction("tx_nov"))
                },
                call.cursor,
            )
        }
        val vm = viewModel(server)
        vm.state.first { it.items.size == 1 && it.month == testMonth }

        vm.selectDay(dayNineteen)
        vm.state.first { it.selectedDay == dayNineteen && !it.isRefreshing }

        vm.previousMonth()
        val october = vm.state.first {
            it.month == JakartaMonth(2026, 10) && it.selectedDay == null && !it.isRefreshing
        }

        assertEquals(null, october.selectedDay)
        assertFalse(october.isFiltered)
        // No request may combine October with a November day.
        assertTrue(server.searchCalls.none { call ->
            call.month == JakartaMonth(2026, 10) && call.day != null
        })
    }

    @Test
    fun `a day outside the month, the future or the retention floor is rejected`() = runTest {
        val server = RecordingServerFinanceRepository()
        server.pageProvider = { call -> paged(emptyList(), call.cursor) }
        val vm = viewModel(server)
        vm.state.first { it.month == testMonth && !it.isLoading && it.items.isEmpty() }
        val callsBefore = server.searchCalls.size

        vm.selectDay(LocalDate.of(2026, 10, 31))
        assertEquals(null, vm.state.value.selectedDay)
        vm.selectDay(LocalDate.of(2026, 11, 20))
        assertEquals(null, vm.state.value.selectedDay)
        assertEquals(callsBefore, server.searchCalls.size)

        // The oldest month of the rolling window is only served from the one-year floor day.
        val oldest = viewModel(server, month = JakartaMonth(2025, 11))
        oldest.state.first { it.month == JakartaMonth(2025, 11) && !it.isLoading }
        val oldestCallsBefore = server.searchCalls.size
        oldest.selectDay(LocalDate.of(2025, 11, 18))
        assertEquals(null, oldest.state.value.selectedDay)
        assertEquals(oldestCallsBefore, server.searchCalls.size)

        oldest.selectDay(LocalDate.of(2025, 11, 19))
        val accepted = oldest.state.first {
            it.selectedDay == LocalDate.of(2025, 11, 19) && !it.isRefreshing
        }
        assertEquals(LocalDate.of(2025, 11, 19), accepted.selectedDay)
        assertEquals(LocalDate.of(2025, 11, 19), server.searchCalls.last().day)
    }

    @Test
    fun `changing the day clears the previous day rows while the new page loads`() = runTest {
        val dayNineteenRows = (0 until 3).map { testTransaction("tx19_$it") }
        val dayEighteenRows = (0 until 3).map { index ->
            testTransaction("tx18_$index").copy(eventAt = Instant.parse("2026-11-18T03:00:00Z"))
        }
        val allRows = dayNineteenRows + dayEighteenRows
        val server = RecordingServerFinanceRepository()
        server.pageProvider = { call ->
            val scoped = if (call.day == null) allRows else allRows.filter { dayOf(it) == call.day }
            paged(scoped, call.cursor)
        }
        val gate = CompletableDeferred<Unit>()
        server.suspendBeforeSearch = { call ->
            if (call.day == dayEighteen) gate.await()
        }
        val vm = viewModel(server)
        vm.state.first { it.items.size == 6 && !it.isLoading }
        vm.selectDay(dayNineteen)
        vm.state.first { it.selectedDay == dayNineteen && it.items.size == 3 && !it.isRefreshing }

        vm.selectDay(dayEighteen)
        val clearing = vm.state.first { it.selectedDay == dayEighteen && it.isLoading }
        assertTrue(clearing.items.isEmpty())

        gate.complete(Unit)
        val loaded = vm.state.first {
            it.selectedDay == dayEighteen && it.items.size == 3 && !it.isRefreshing
        }
        assertEquals(listOf("tx18_0", "tx18_1", "tx18_2"), loaded.items.map { it.id })
    }

    @Test
    fun `the picker range is bounded by the displayed month and today`() = runTest {
        val server = RecordingServerFinanceRepository()
        server.pageProvider = { call -> paged(emptyList(), call.cursor) }
        val vm = viewModel(server)
        vm.state.first { it.month == testMonth && !it.isLoading }
        assertEquals(LocalDate.of(2026, 11, 1)..today, vm.selectableDayRange())

        val oldest = viewModel(server, month = JakartaMonth(2025, 11))
        oldest.state.first { it.month == JakartaMonth(2025, 11) && !it.isLoading }
        assertEquals(
            LocalDate.of(2025, 11, 19)..LocalDate.of(2025, 11, 30),
            oldest.selectableDayRange(),
        )
    }

    @Test
    fun `the day contract is month, retention and today in one pure rule`() {
        val window = RetentionWindow.of(testNow)

        assertTrue(isDayInMonthAndRetention(today, testMonth, window, today))
        assertTrue(isDayInMonthAndRetention(LocalDate.of(2026, 11, 1), testMonth, window, today))
        assertFalse(isDayInMonthAndRetention(LocalDate.of(2026, 11, 20), testMonth, window, today))
        assertFalse(isDayInMonthAndRetention(LocalDate.of(2026, 10, 31), testMonth, window, today))

        val oldestMonth = JakartaMonth(2025, 11)
        assertFalse(isDayInMonthAndRetention(LocalDate.of(2025, 11, 18), oldestMonth, window, today))
        assertTrue(isDayInMonthAndRetention(LocalDate.of(2025, 11, 19), oldestMonth, window, today))
        assertFalse(
            isDayInMonthAndRetention(
                LocalDate.of(2025, 10, 31),
                JakartaMonth(2025, 10),
                window,
                today,
            ),
        )
    }

    @Test
    fun `legacy mode narrows the month snapshot locally and keeps the month count`() = runTest {
        val rows = listOf(
            testTransaction("t19"),
            testTransaction("t18").copy(eventAt = Instant.parse("2026-11-18T03:00:00Z")),
        )
        val vm = viewModel(rows = rows)
        vm.state.first { it.items.size == 2 && !it.isLoading }

        vm.selectDay(dayEighteen)
        val filtered = vm.state.first { it.selectedDay == dayEighteen && it.items.size == 1 }

        assertEquals(listOf("t18"), filtered.visibleItems.map { it.id })
        assertEquals(2, filtered.monthTransactionCount)
        assertFalse(filtered.isServerMode)

        vm.selectDay(null)
        val cleared = vm.state.first { it.selectedDay == null && it.items.size == 2 }
        assertEquals(2, cleared.visibleItems.size)
    }
}
