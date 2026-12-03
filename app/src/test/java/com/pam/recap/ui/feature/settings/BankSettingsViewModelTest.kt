package com.pam.recap.ui.feature.settings

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.BankSelection
import com.pam.recap.testing.FakeSessionRepository
import com.pam.recap.ui.feature.transactions.RecordingServerFinanceRepository
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * FR-85: the Settings → Bank surface splits active/archived rows, hides catalog entries the owner
 * already has (including archived ones), and sends catalog/custom add, custom rename, archive and
 * restore through the owner-scoped repository. A refused last-active archive surfaces the typed
 * validation and keeps the bank in the list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BankSettingsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val now = Instant.parse("2026-12-03T07:00:00Z")
    private lateinit var sessions: FakeSessionRepository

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
    fun `load splits active and archived and hides owned catalog entries`() = runTest(dispatcher) {
        val repo = FakeBankRepository().apply {
            active += listOf(
                bank("ub_mandiri", "Bank Mandiri", catalogId = "bank_mandiri"),
                bank("ub_custom", "Bank Daerah", catalogId = null, customName = "Bank Daerah"),
            )
            archived += bank(
                "ub_bri",
                "Bank BRI",
                catalogId = "bank_bri",
                archivedAt = "2026-12-01T00:00:00Z",
            )
            catalog += listOf(
                bank("bank_mandiri", "Bank Mandiri", catalogId = "bank_mandiri"),
                bank("bank_bri", "Bank BRI", catalogId = "bank_bri"),
                bank(
                    "bank_bca",
                    "Bank BCA",
                    catalogId = "bank_bca",
                    aliases = listOf("BCA Digital"),
                ),
            )
        }

        val viewModel = BankSettingsViewModel(sessions, repo)

        assertEquals(listOf("ub_mandiri", "ub_custom"), viewModel.state.value.active.map { it.id })
        assertEquals(listOf("ub_bri"), viewModel.state.value.archived.map { it.id })
        assertEquals(listOf("bank_bca"), viewModel.state.value.catalogMatches.map { it.catalogId })

        viewModel.setCatalogQuery("digital")
        assertEquals(listOf("bank_bca"), viewModel.state.value.catalogMatches.map { it.catalogId })

        viewModel.setCatalogQuery("tidak ada")
        assertTrue(viewModel.state.value.catalogMatches.isEmpty())
    }

    @Test
    fun `add rename archive and restore reach the owner repository and refresh`() = runTest(dispatcher) {
        val repo = FakeBankRepository().apply {
            active += bank("ub_mandiri", "Bank Mandiri", catalogId = "bank_mandiri")
        }
        val viewModel = BankSettingsViewModel(sessions, repo)

        viewModel.toggleAdd()
        viewModel.setCustomName("  Bank Daerah  ")
        viewModel.addCustom()

        assertEquals(listOf("u_owner"), repo.addOwners)
        assertEquals(listOf(BankSelection.Custom("Bank Daerah")), repo.addSelections)
        val custom = viewModel.state.value.active.first { it.customName == "Bank Daerah" }

        viewModel.startRename(custom)
        viewModel.setRenameValue("Bank Daerah Baru")
        viewModel.confirmRename()

        assertEquals(
            "Bank Daerah Baru",
            viewModel.state.value.active.first { it.id == custom.id }.displayName,
        )

        val renamed = viewModel.state.value.active.first { it.id == custom.id }
        viewModel.requestArchive(renamed)
        viewModel.confirmArchive()

        assertTrue(viewModel.state.value.active.none { it.id == custom.id })
        assertEquals(listOf(custom.id), viewModel.state.value.archived.map { it.id })

        viewModel.restore(viewModel.state.value.archived.first())

        assertTrue(viewModel.state.value.archived.isEmpty())
        assertEquals(
            listOf("ub_mandiri", custom.id),
            viewModel.state.value.active.map { it.id },
        )
    }

    @Test
    fun `catalog add sends the catalog selection and clears the add panel`() = runTest(dispatcher) {
        val repo = FakeBankRepository().apply {
            catalog += bank("bank_bca", "Bank BCA", catalogId = "bank_bca")
        }
        val viewModel = BankSettingsViewModel(sessions, repo)

        viewModel.toggleAdd()
        viewModel.addCatalog(viewModel.state.value.catalogMatches.first())

        assertEquals(listOf(BankSelection.Catalog("bank_bca")), repo.addSelections)
        assertTrue(viewModel.state.value.addOpen.not())
        assertEquals(listOf("bank_bca"), viewModel.state.value.active.map { it.catalogId })
    }

    @Test
    fun `last active archive is a validation error and keeps the bank`() = runTest(dispatcher) {
        val onlyBank = bank("ub_mandiri", "Bank Mandiri", catalogId = "bank_mandiri")
        val repo = FakeBankRepository().apply {
            active += onlyBank
            archiveFailure = Outcome.Failure(
                AppError.Validation(AppErrorRules.LAST_ACTIVE_BANK),
            )
        }
        val viewModel = BankSettingsViewModel(sessions, repo)

        viewModel.requestArchive(onlyBank)
        viewModel.confirmArchive()

        val error = viewModel.state.value.error
        assertTrue(error is AppError.Validation)
        assertEquals(AppErrorRules.LAST_ACTIVE_BANK, (error as AppError.Validation).rule)
        assertNull(viewModel.state.value.archiveTarget)
        assertEquals(listOf(onlyBank.id), viewModel.state.value.active.map { it.id })
    }

    private fun bank(
        id: String,
        name: String,
        catalogId: String?,
        customName: String? = null,
        aliases: List<String> = emptyList(),
        archivedAt: String? = null,
    ): BankOption = BankOption(
        id = id,
        displayName = name,
        catalogId = catalogId,
        customName = customName,
        aliases = aliases,
        isActive = archivedAt == null,
        archivedAt = archivedAt,
    )
}

/** Stateful bank double; every other finance call keeps the recording base implementation. */
private class FakeBankRepository : RecordingServerFinanceRepository() {

    val active = mutableListOf<BankOption>()
    val archived = mutableListOf<BankOption>()
    val catalog = mutableListOf<BankOption>()

    var archiveFailure: Outcome<BankOption>? = null

    val addOwners = mutableListOf<String>()
    val addSelections = mutableListOf<BankSelection>()

    override suspend fun banks(
        ownerId: String,
        includeArchived: Boolean,
    ): Outcome<List<BankOption>> = Outcome.Success(
        if (includeArchived) active + archived else active,
    )

    override suspend fun bankCatalog(ownerId: String): Outcome<List<BankOption>> =
        Outcome.Success(catalog)

    override suspend fun addBank(
        ownerId: String,
        selection: BankSelection,
    ): Outcome<BankOption> {
        addOwners += ownerId
        addSelections += selection
        val created = when (selection) {
            is BankSelection.Catalog -> {
                val option = catalog.first { it.catalogId == selection.catalogId }
                option.copy(id = "ub_new_${addSelections.size}", isActive = true, archivedAt = null)
            }
            is BankSelection.Custom -> BankOption(
                id = "ub_new_${addSelections.size}",
                displayName = selection.customName,
                catalogId = null,
                customName = selection.customName,
            )
        }
        active += created
        return Outcome.Success(created)
    }

    override suspend fun updateBank(
        ownerId: String,
        bankId: String,
        customName: String?,
        archived: Boolean?,
    ): Outcome<BankOption> {
        archiveFailure?.let { return it }
        val current = (active + this.archived).firstOrNull { it.id == bankId }
            ?: return Outcome.Failure(AppError.NotFound("bank"))
        val updated = current.copy(
            displayName = customName ?: current.displayName,
            customName = customName ?: current.customName,
            isActive = archived != true,
            archivedAt = when (archived) {
                true -> "2026-12-03T00:00:00Z"
                false -> null
                null -> current.archivedAt
            },
        )
        when (archived) {
            true -> {
                active.removeAll { it.id == bankId }
                this.archived += updated
            }
            false -> {
                this.archived.removeAll { it.id == bankId }
                active += updated
            }
            null -> {
                active.replaceAll { if (it.id == bankId) updated else it }
                this.archived.replaceAll { if (it.id == bankId) updated else it }
            }
        }
        return Outcome.Success(updated)
    }
}
