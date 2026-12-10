package com.pam.recap.ui.feature.settings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.data.security.DeletionReceiptStore
import com.pam.recap.domain.repository.BackendDeletionSync
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * R-08 status screen: PENDING while active rows are being removed, COMPLETED when done, and
 * CANCELLED when the owner withdrew the request before the sweep ran.
 */
data class DeletionStatusUiState(
    val loading: Boolean = true,
    val state: String? = null,
    val slaDays: Int = 7,
    val receipt: String = "",
    val error: AppError? = null,
) {
    /** Single source of mapping for the three receipt states and their copy. */
    val phase: DeletionStatusPhase get() = DeletionStatusPhase.from(state)
}

/**
 * Reads `GET /v1/deletion-receipts/{token}` without a session: the receipt is the capability, so
 * this screen still works after the deletion request revoked the access and refresh tokens (R-08).
 * The receipt comes from the route when the 202 just happened, from the owner-keyed store when
 * Settings re-enters, or from the provenance-gated signed-out pointer behind the sign-in screen.
 */
@HiltViewModel
class DeletionStatusViewModel @Inject constructor(
    private val backendDeletion: BackendDeletionSync,
    private val receipts: DeletionReceiptStore,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val routeReceipt: String? = savedStateHandle.get<String>("receipt")
    private val routeOwnerId: String? = savedStateHandle.get<String>("ownerId")

    private val _state = MutableStateFlow(DeletionStatusUiState())
    val state: StateFlow<DeletionStatusUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        // Settings re-entry names its owner, so another account's newer receipt on the same device
        // must not be opened. The 202 route carries the receipt itself; the signed-out entry has no
        // route argument and may only read the last receipt while it belongs to the account that
        // last used this install — otherwise no status is opened.
        val receipt = when {
            !routeReceipt.isNullOrBlank() -> routeReceipt
            !routeOwnerId.isNullOrBlank() -> receipts.read(routeOwnerId)
            else -> receipts.readSignedOut()
        }
        if (receipt.isNullOrBlank()) {
            _state.update {
                it.copy(
                    loading = false,
                    state = null,
                    receipt = "",
                    error = AppError.NotFound("deletion_receipt"),
                )
            }
            return
        }
        _state.update { it.copy(loading = true, receipt = receipt, error = null) }
        viewModelScope.launch {
            when (val result = backendDeletion.status(receipt)) {
                is Outcome.Success -> _state.update {
                    it.copy(
                        loading = false,
                        state = result.value.state,
                        slaDays = result.value.slaDays,
                        error = null,
                    )
                }
                is Outcome.Failure -> _state.update {
                    it.copy(loading = false, error = result.error)
                }
            }
        }
    }

    /** Called only after the user has saved the receipt; the next deletion overwrites it anyway. */
    fun forgetReceipt() {
        receipts.clearLast()
    }
}
