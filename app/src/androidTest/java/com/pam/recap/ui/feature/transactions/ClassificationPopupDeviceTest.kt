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
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pam.recap.ui.theme.PamTheme
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Exercise the real device timeout without sending bank transactions to a provider. */
@RunWith(AndroidJUnit4::class)
class ClassificationPopupDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun latestMessageReplacesPreviousOneAndExpires() {
        val state = mutableStateOf(TransactionsUiState())
        val dismissed = AtomicInteger()
        compose.setContent {
            PamTheme {
                Box(Modifier.fillMaxSize()) {
                    Text("Baris uji")
                    ClassificationFeedback(
                        state = state.value,
                        onDismiss = {
                            state.value = TransactionsUiState()
                            dismissed.incrementAndGet()
                        },
                        onRetry = {},
                        onOpenSettings = {},
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
        val anchor = compose.onNodeWithText("Baris uji")
        val before = anchor.getUnclippedBoundsInRoot()
        compose.runOnIdle {
            state.value = TransactionsUiState(
                classificationStatus = "review_only",
                classificationReviewCount = 776,
                classificationReviewReasons = listOf("ambiguous", "not_eligible_personal_transfer"),
            )
        }
        compose.onAllNodesWithText("776", substring = true).assertCountEquals(1)
        compose.runOnIdle {
            state.value = TransactionsUiState(
                classificationStatus = "done",
                classificationProcessed = 123,
                classificationProvisional = 17,
            )
        }
        compose.onAllNodesWithText("776", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("123", substring = true).assertCountEquals(1)
        compose.onAllNodesWithText("17", substring = true).assertCountEquals(1)
        assertEquals(before, anchor.getUnclippedBoundsInRoot())
        compose.waitUntil(timeoutMillis = 12_000) { dismissed.get() == 1 }
        compose.onAllNodesWithText("123", substring = true).assertCountEquals(0)
        assertEquals(before, anchor.getUnclippedBoundsInRoot())
    }
}
