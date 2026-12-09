package com.pam.recap.ui.feature.settings

import com.pam.recap.R
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * R-08 regression: the receipt endpoint reports PENDING, COMPLETED and CANCELLED. Each token keeps
 * its own copy, and an unknown token must never be rendered as completed or cancelled.
 */
class DeletionStatusPhaseTest {

    @Test
    fun `pending maps to the processing copy`() {
        val state = DeletionStatusUiState(state = "PENDING")

        assertEquals(DeletionStatusPhase.PENDING, state.phase)
        assertEquals(R.string.deletion_status_pending, state.phase.titleRes)
        assertEquals(R.string.deletion_status_body_pending, state.phase.bodyRes)
    }

    @Test
    fun `completed maps to the finished copy`() {
        val state = DeletionStatusUiState(state = "COMPLETED")

        assertEquals(DeletionStatusPhase.COMPLETED, state.phase)
        assertEquals(R.string.deletion_status_completed, state.phase.titleRes)
        assertEquals(R.string.deletion_status_body_completed, state.phase.bodyRes)
    }

    @Test
    fun `cancelled maps to the withdrawn copy`() {
        val state = DeletionStatusUiState(state = "CANCELLED")

        assertEquals(DeletionStatusPhase.CANCELLED, state.phase)
        assertEquals(R.string.deletion_status_cancelled, state.phase.titleRes)
        assertEquals(R.string.deletion_status_body_cancelled, state.phase.bodyRes)
    }

    @Test
    fun `unknown and missing states keep the pending copy`() {
        assertEquals(DeletionStatusPhase.PENDING, DeletionStatusUiState(state = null).phase)
        assertEquals(DeletionStatusPhase.PENDING, DeletionStatusUiState(state = "RUNNING").phase)
        assertEquals(DeletionStatusPhase.PENDING, DeletionStatusUiState(state = "").phase)
    }
}
