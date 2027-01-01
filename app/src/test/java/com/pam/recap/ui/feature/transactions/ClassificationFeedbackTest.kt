package com.pam.recap.ui.feature.transactions

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.pam.recap.R
import com.pam.recap.domain.model.Category
import com.pam.recap.domain.model.CategoryOrigin
import com.pam.recap.ui.theme.PamTheme
import com.pam.recap.ui.util.categoryLabelRes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "id-rID-w411dp-h891dp-xxhdpi")
class ClassificationFeedbackTest {
    @get:Rule val compose = createComposeRule()

    @Test fun multipleReasonsShowOneTransientMessageWithoutMovingContent() {
        val state = mutableStateOf(TransactionsUiState())
        var dismissed = 0
        compose.setContent {
            PamTheme {
                Box(Modifier.fillMaxSize()) {
                    Text("Baris transaksi")
                    ClassificationFeedback(
                        state.value, { dismissed++; state.value = TransactionsUiState() },
                        {}, {}, Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
        val row = compose.onNodeWithText("Baris transaksi")
        val before = row.getUnclippedBoundsInRoot()
        compose.runOnIdle {
            state.value = TransactionsUiState(
                classificationStatus = "review_only",
                classificationReviewCount = 776,
                classificationReviewReasons = listOf("ambiguous", "not_eligible_personal_transfer"),
            )
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(500)
        assertEquals(0, dismissed)
        compose.onAllNodesWithText("776", substring = true).assertCountEquals(1)
        compose.onAllNodesWithText("Perlu tinjauan", substring = true).assertCountEquals(0)
        assertEquals(before, row.getUnclippedBoundsInRoot())
        compose.mainClock.advanceTimeBy(6500)
        compose.onAllNodesWithText("776", substring = true).assertCountEquals(0)
        assertEquals(1, dismissed)
        assertEquals(before, row.getUnclippedBoundsInRoot())
    }

    @Test fun onlyRuleFallbackShowsProvisionalLabel() {
        val row = testTransaction("row").copy(
            category = Category.OTHER_EXPENSE, categoryOrigin = CategoryOrigin.RULE,
            categoryReason = "provisional_other",
        )
        assertEquals(R.string.category_other_provisional, categoryLabelRes(row))
        assertEquals(R.string.category_other_expense, categoryLabelRes(row.copy(categoryOrigin = CategoryOrigin.USER)))
        assertEquals(R.string.category_other_expense, categoryLabelRes(row.copy(categoryReason = null)))
    }
}
