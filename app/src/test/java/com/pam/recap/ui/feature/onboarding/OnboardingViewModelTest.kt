package com.pam.recap.ui.feature.onboarding

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.BankSelection
import com.pam.recap.domain.repository.OnboardingRepository
import com.pam.recap.testing.FakeSessionRepository
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Daftar (FR-83/84): catalog search covers names and aliases, Bank Lain requires a 1–80 character
 * name, both kinds of selection reach one completion call, and a failed call leaves the owner on
 * the screen with the selections intact.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val now = Instant.parse("2026-12-03T07:00:00Z")

    private lateinit var sessions: FakeSessionRepository

    private val catalog = listOf(
        bank(id = "cat_mandiri", name = "Bank Mandiri", aliases = listOf("Livin", "Mandiri")),
        bank(id = "cat_bri", name = "Bank BRI", aliases = listOf("BRImo")),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        sessions = FakeSessionRepository(
            Session(
                ownerId = "u_owner",
                displayName = "Andhika",
                mailboxLabel = "andhika@example.com",
                signedInAt = now,
                isDemo = false,
            ),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `catalog search matches display name and alias`() = runTest(dispatcher) {
        val vm = OnboardingViewModel(sessions, FakeOnboarding(catalog))

        assertEquals(2, vm.state.value.filteredBanks.size)

        vm.setQuery("livin")
        assertEquals(listOf("cat_mandiri"), vm.state.value.filteredBanks.map { it.id })

        vm.setQuery("brimo")
        assertEquals(listOf("cat_bri"), vm.state.value.filteredBanks.map { it.id })

        vm.setQuery("tidak ada")
        assertTrue(vm.state.value.filteredBanks.isEmpty())
    }

    @Test
    fun `custom name is required to be 1 to 80 characters`() = runTest(dispatcher) {
        val vm = OnboardingViewModel(sessions, FakeOnboarding(catalog))
        vm.showCustomName()

        vm.setCustomName("   ")
        assertTrue(vm.state.value.customNameError)
        assertFalse(vm.state.value.canSubmit)

        vm.setCustomName("x".repeat(81))
        assertTrue(vm.state.value.customNameError)
        assertFalse(vm.state.value.canSubmit)

        vm.setCustomName("  Bank Daerah  ")
        assertFalse(vm.state.value.customNameError)
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `continue keeps the selection and opens the gmail step`() = runTest(dispatcher) {
        val onboarding = FakeOnboarding(catalog)
        val vm = OnboardingViewModel(sessions, onboarding)

        vm.toggle("cat_bri")
        vm.continueToGmail()

        assertEquals(OnboardingStep.GMAIL, vm.state.value.step)
        assertEquals(null, onboarding.lastSelections)
        assertFalse(vm.state.value.completed)

        vm.backToBanks()
        assertEquals(OnboardingStep.BANKS, vm.state.value.step)
        assertEquals(setOf("cat_bri"), vm.state.value.selected)
    }

    @Test
    fun `choosing skip sends catalog and trimmed custom selections together`() = runTest(dispatcher) {
        val onboarding = FakeOnboarding(catalog)
        val vm = OnboardingViewModel(sessions, onboarding)

        vm.toggle("cat_bri")
        vm.showCustomName()
        vm.setCustomName("  Bank Daerah  ")
        vm.continueToGmail()
        vm.chooseGmail(connect = false)

        assertEquals(
            listOf(BankSelection.Catalog("cat_bri"), BankSelection.Custom("Bank Daerah")),
            onboarding.lastSelections,
        )
        assertEquals("SKIP", onboarding.lastGmailChoice)
        assertTrue(vm.state.value.completed)
        assertFalse(vm.state.value.completedWithConnect)
    }

    @Test
    fun `choosing connect records the connect hint`() = runTest(dispatcher) {
        val onboarding = FakeOnboarding(catalog)
        val vm = OnboardingViewModel(sessions, onboarding)

        vm.toggle("cat_mandiri")
        vm.continueToGmail()
        vm.chooseGmail(connect = true)

        assertEquals("CONNECT", onboarding.lastGmailChoice)
        assertTrue(vm.state.value.completed)
        assertTrue(vm.state.value.completedWithConnect)
    }

    @Test
    fun `failed completion stays on Daftar with selections intact`() = runTest(dispatcher) {
        val onboarding = FakeOnboarding(
            catalog = catalog,
            completeResult = Outcome.Failure(
                AppError.Validation(com.pam.recap.core.result.AppErrorRules.INVALID_BANK_SELECTION),
            ),
        )
        val vm = OnboardingViewModel(sessions, onboarding)

        vm.toggle("cat_mandiri")
        vm.continueToGmail()
        vm.chooseGmail(connect = false)

        assertFalse(vm.state.value.completed)
        assertFalse(vm.state.value.submitting)
        assertNotNull(vm.state.value.error)
        assertEquals(OnboardingStep.GMAIL, vm.state.value.step)
        assertEquals(setOf("cat_mandiri"), vm.state.value.selected)
        assertEquals(listOf(BankSelection.Catalog("cat_mandiri")), onboarding.lastSelections)
    }

    @Test
    fun `a failed completion can be retried without losing the bank`() = runTest(dispatcher) {
        val onboarding = FakeOnboarding(
            catalog = catalog,
            completeResult = Outcome.Failure(AppError.Network("backend_unreachable")),
        )
        val vm = OnboardingViewModel(sessions, onboarding)

        vm.toggle("cat_bri")
        vm.continueToGmail()
        vm.chooseGmail(connect = false)
        assertFalse(vm.state.value.completed)
        assertFalse(vm.state.value.submitting)

        onboarding.completeResult = Outcome.Success(Unit)
        vm.chooseGmail(connect = false)

        assertTrue(vm.state.value.completed)
        assertEquals(setOf("cat_bri"), vm.state.value.selected)
        assertEquals(listOf(BankSelection.Catalog("cat_bri")), onboarding.lastSelections)
        assertEquals("SKIP", onboarding.lastGmailChoice)
    }

    @Test
    fun `a dead onboarding session returns to sign-in instead of looping`() = runTest(dispatcher) {
        val onboarding = FakeOnboarding(
            catalog = catalog,
            completeResult = Outcome.Failure(AppError.Unauthorized("backend_401")),
        )
        val vm = OnboardingViewModel(sessions, onboarding)

        vm.toggle("cat_mandiri")
        vm.continueToGmail()
        vm.chooseGmail(connect = false)

        assertFalse(vm.state.value.completed)
        assertFalse(vm.state.value.submitting)
        assertTrue(vm.state.value.error is AppError.Unauthorized)
        // The gate observes no session and replaces Daftar with the Google entry screen.
        assertEquals(null, sessions.current())
    }

    @Test
    fun `a dead session during catalog load also returns to sign-in`() = runTest(dispatcher) {
        sessions = FakeSessionRepository(
            Session(
                ownerId = "u_owner",
                displayName = "Andhika",
                mailboxLabel = "andhika@example.com",
                signedInAt = now,
                isDemo = false,
                needsOnboarding = true,
            ),
        )
        val onboarding = FakeOnboarding(
            catalog = catalog,
            catalogResult = Outcome.Failure(AppError.Unauthorized("backend_401")),
        )
        val vm = OnboardingViewModel(sessions, onboarding)

        assertFalse(vm.state.value.loading)
        assertTrue(vm.state.value.error is AppError.Unauthorized)
        assertEquals(null, sessions.current())
    }

    @Test
    fun `empty selection cannot submit`() = runTest(dispatcher) {
        val onboarding = FakeOnboarding(catalog)
        val vm = OnboardingViewModel(sessions, onboarding)

        vm.continueToGmail()
        vm.chooseGmail(connect = false)

        assertFalse(vm.state.value.canSubmit)
        assertEquals(OnboardingStep.BANKS, vm.state.value.step)
        assertEquals(null, onboarding.lastSelections)
    }

    private fun bank(id: String, name: String, aliases: List<String>): BankOption =
        BankOption(id = id, displayName = name, catalogId = id, aliases = aliases)
}

private class FakeOnboarding(
    private val catalog: List<BankOption>,
    var completeResult: Outcome<Unit> = Outcome.Success(Unit),
    private val catalogResult: Outcome<List<BankOption>>? = null,
) : OnboardingRepository {

    var lastSelections: List<BankSelection>? = null
    var lastGmailChoice: String? = null

    override suspend fun catalog(ownerId: String): Outcome<List<BankOption>> =
        catalogResult ?: Outcome.Success(catalog)

    override suspend fun complete(
        ownerId: String,
        selections: List<BankSelection>,
        gmailChoice: String?,
    ): Outcome<Unit> {
        lastSelections = selections
        lastGmailChoice = gmailChoice
        return completeResult
    }
}
