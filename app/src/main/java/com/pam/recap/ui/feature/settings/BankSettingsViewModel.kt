package com.pam.recap.ui.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.repository.BankChangeBus
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.BankSelection
import com.pam.recap.domain.repository.ServerFinanceRepository
import com.pam.recap.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Pengaturan → Bank (FR-85): the owner's active/archived banks, the reviewed catalog that can be
 * added, and one custom "Bank Lain" name. Mutations are owner-scoped server writes; only after a
 * confirmed write does [BankChangeBus] tell Beranda/Transaksi/Analisis to re-scope, and the list is
 * re-read from the server rather than patched locally.
 */
data class BankSettingsUiState(
    val isLoading: Boolean = true,
    val serverEnabled: Boolean = true,
    val active: List<BankOption> = emptyList(),
    val archived: List<BankOption> = emptyList(),
    val catalog: List<BankOption> = emptyList(),
    val catalogQuery: String = "",
    val addOpen: Boolean = false,
    val customName: String = "",
    val busy: Boolean = false,
    val error: AppError? = null,
    val archiveTarget: BankOption? = null,
    val renameTarget: BankOption? = null,
    val renameValue: String = "",
) {
    /**
     * Catalog rows the owner does not have. A bank already present in the active or archived list
     * is offered through its owner row (restore), never added a second time.
     */
    val catalogMatches: List<BankOption>
        get() {
            val needle = catalogQuery.trim()
            val owned = (active + archived).mapNotNull { it.catalogId }.toSet()
            return catalog.filter { option ->
                option.catalogId !in owned && (
                    needle.isEmpty() ||
                        option.displayName.contains(needle, ignoreCase = true) ||
                        option.aliases.any { it.contains(needle, ignoreCase = true) } ||
                        option.stableCode?.contains(needle, ignoreCase = true) == true
                    )
            }
        }

    val trimmedCustomName: String get() = customName.trim()

    val customNameError: Boolean
        get() = customName.isNotEmpty() &&
            (trimmedCustomName.isEmpty() || trimmedCustomName.length > MAX_CUSTOM_BANK_NAME)

    val canAddCustom: Boolean
        get() = !busy && trimmedCustomName.length in 1..MAX_CUSTOM_BANK_NAME

    val renameInvalid: Boolean
        get() = renameValue.trim().length !in 1..MAX_CUSTOM_BANK_NAME

    companion object {
        const val MAX_CUSTOM_BANK_NAME = 80
    }
}

@HiltViewModel
class BankSettingsViewModel @Inject constructor(
    private val sessions: SessionRepository,
    private val finance: ServerFinanceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        BankSettingsUiState(serverEnabled = finance.isEnabled),
    )
    val state: StateFlow<BankSettingsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        refresh(showLoading = true)
    }

    fun toggleAdd() {
        _state.update {
            it.copy(
                addOpen = !it.addOpen,
                catalogQuery = "",
                customName = "",
                error = null,
            )
        }
    }

    fun setCatalogQuery(value: String) {
        _state.update { it.copy(catalogQuery = value) }
    }

    fun setCustomName(value: String) {
        _state.update { it.copy(customName = value, error = null) }
    }

    fun addCatalog(bank: BankOption) {
        val catalogId = bank.catalogId ?: return
        mutate { ownerId -> finance.addBank(ownerId, BankSelection.Catalog(catalogId)) }
    }

    fun addCustom() {
        val name = _state.value.trimmedCustomName
        if (name.length !in 1..BankSettingsUiState.MAX_CUSTOM_BANK_NAME) return
        mutate { ownerId -> finance.addBank(ownerId, BankSelection.Custom(name)) }
    }

    fun startRename(bank: BankOption) {
        if (!bank.isCustom) return
        _state.update {
            it.copy(
                renameTarget = bank,
                renameValue = bank.customName ?: bank.displayName,
                error = null,
            )
        }
    }

    fun setRenameValue(value: String) {
        _state.update { it.copy(renameValue = value) }
    }

    fun cancelRename() {
        _state.update { it.copy(renameTarget = null, renameValue = "") }
    }

    fun confirmRename() {
        val target = _state.value.renameTarget ?: return
        if (_state.value.renameInvalid) return
        val name = _state.value.renameValue.trim()
        mutate { ownerId -> finance.updateBank(ownerId, target.id, customName = name) }
    }

    fun requestArchive(bank: BankOption) {
        _state.update { it.copy(archiveTarget = bank, error = null) }
    }

    fun cancelArchive() {
        _state.update { it.copy(archiveTarget = null) }
    }

    fun confirmArchive() {
        val target = _state.value.archiveTarget ?: return
        mutate { ownerId -> finance.updateBank(ownerId, target.id, archived = true) }
    }

    fun restore(bank: BankOption) {
        mutate { ownerId -> finance.updateBank(ownerId, bank.id, archived = false) }
    }

    private fun refresh(showLoading: Boolean) {
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId
            if (ownerId == null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = AppError.Validation(AppErrorRules.NOT_SIGNED_IN),
                    )
                }
                return@launch
            }
            if (!finance.isEnabled) {
                _state.update { it.copy(isLoading = false, serverEnabled = false) }
                return@launch
            }
            if (showLoading) {
                _state.update { it.copy(isLoading = true, error = null) }
            }
            when (val banks = finance.banks(ownerId, includeArchived = true)) {
                is Outcome.Failure -> {
                    _state.update { it.copy(isLoading = false, error = banks.error) }
                }
                is Outcome.Success -> {
                    when (val catalog = finance.bankCatalog(ownerId)) {
                        is Outcome.Failure -> {
                            _state.update { it.copy(isLoading = false, error = catalog.error) }
                        }
                        is Outcome.Success -> {
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    active = banks.value.filter { bank -> bank.archivedAt == null },
                                    archived = banks.value.filter { bank -> bank.archivedAt != null },
                                    catalog = catalog.value,
                                    error = null,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Runs one owner-scoped mutation, then re-reads both lists. On failure the typed error stays on
     * screen (notably `last_active_bank`), and the bank list is left untouched.
     */
    private fun mutate(request: suspend (ownerId: String) -> Outcome<*>) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val ownerId = sessions.current()?.ownerId
            if (ownerId == null) {
                _state.update {
                    it.copy(
                        busy = false,
                        error = AppError.Validation(AppErrorRules.NOT_SIGNED_IN),
                    )
                }
                return@launch
            }
            when (val result = request(ownerId)) {
                is Outcome.Success -> {
                    BankChangeBus.notify(ownerId)
                    _state.update {
                        it.copy(
                            busy = false,
                            addOpen = false,
                            catalogQuery = "",
                            customName = "",
                            archiveTarget = null,
                            renameTarget = null,
                            renameValue = "",
                        )
                    }
                    refresh(showLoading = false)
                }
                is Outcome.Failure -> {
                    // Close the dialog so its modal cannot hide the explanation, especially the
                    // server's last-active-bank refusal.
                    _state.update {
                        it.copy(
                            busy = false,
                            error = result.error,
                            archiveTarget = null,
                            renameTarget = null,
                        )
                    }
                }
            }
        }
    }
}
