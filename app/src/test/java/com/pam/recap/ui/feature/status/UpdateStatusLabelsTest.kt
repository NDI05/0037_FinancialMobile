package com.pam.recap.ui.feature.status

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.R
import com.pam.recap.core.result.AppError
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.core.time.RetentionWindow
import com.pam.recap.ui.components.UpdateStatusPill
import com.pam.recap.ui.theme.PamTheme
import com.pam.recap.ui.util.PamDateFormat
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Short status labels for the one top-bar surface (mandate §6): an import says it is taking history,
 * a category backlog says it is waiting for AI, unresolved rows say they need a review, and a failed
 * run offers exactly one "Coba lagi" action inside the single sheet.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-mdpi")
class UpdateStatusLabelsTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val open = context.getString(R.string.update_status_open)

    private fun spoken(labelRes: Int): String = "$open: ${context.getString(labelRes)}"

    private fun setPill(status: UpdateStatusUi, fontScale: Float = 1f) {
        compose.setContent {
            PamTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(base.density, fontScale = fontScale),
                ) {
                    UpdateStatusPill(status = status, onClick = {})
                }
            }
        }
    }

    @Test
    fun `an import in flight reads as taking history`() {
        setPill(UpdateStatusUi(headline = UpdateHeadline.FETCHING))

        compose.onNodeWithContentDescription(spoken(R.string.update_status_indicator_fetching))
            .assertExists()
    }

    @Test
    fun `a category backlog reads as waiting for AI`() {
        setPill(UpdateStatusUi(headline = UpdateHeadline.WAITING))

        compose.onNodeWithContentDescription(spoken(R.string.update_status_indicator_waiting))
            .assertExists()
    }

    @Test
    fun `unresolved rows read as needing review instead of a failure`() {
        setPill(
            UpdateStatusUi(
                headline = UpdateHeadline.NEEDS_ATTENTION,
                attention = listOf(
                    AttentionItem("unresolved_items", AttentionItem.Scope.TRANSACTIONS),
                ),
            ),
        )

        val review = spoken(R.string.update_status_indicator_review)
        compose.onNodeWithContentDescription(
            "$review. ${context.getString(R.string.update_status_cd_review)}",
            substring = true,
        ).assertExists()
    }

    @Test
    fun `a failed run keeps the generic attention label`() {
        setPill(
            UpdateStatusUi(
                headline = UpdateHeadline.NEEDS_ATTENTION,
                attention = listOf(
                    AttentionItem("permission_required", AttentionItem.Scope.TRANSACTIONS),
                ),
            ),
        )

        compose.onNodeWithContentDescription(
            spoken(R.string.update_status_indicator_attention),
            substring = true,
        ).assertExists()
    }

    @Test
    fun `a hosted build hides the stale legacy failure from the pill`() {
        val legacy = UpdateStatusUi(
            headline = UpdateHeadline.NEEDS_ATTENTION,
            attention = listOf(
                AttentionItem("watermark_unavailable", AttentionItem.Scope.TRANSACTIONS),
            ),
            syncError = AppError.Network("io"),
        )

        setPill(legacy.forHostedGmail(hosted = true))

        compose.onNodeWithContentDescription(spoken(R.string.update_status_indicator_idle))
            .assertExists()
        compose.onNodeWithContentDescription(
            context.getString(R.string.update_status_indicator_attention),
            substring = true,
        ).assertDoesNotExist()
    }

    @Test
    fun `a hosted build still surfaces a real category failure in the pill`() {
        val legacy = UpdateStatusUi(
            headline = UpdateHeadline.NEEDS_ATTENTION,
            attention = listOf(
                AttentionItem("watermark_unavailable", AttentionItem.Scope.TRANSACTIONS),
                AttentionItem("category_unavailable", AttentionItem.Scope.CATEGORIES),
            ),
        )

        setPill(legacy.forHostedGmail(hosted = true))

        compose.onNodeWithContentDescription(
            spoken(R.string.update_status_indicator_attention),
            substring = true,
        ).assertExists()
    }

    @Test
    fun `the status sheet has one retry action for a failed run`() {
        compose.setContent {
            PamTheme {
                UpdateStatusSheet(
                    status = UpdateStatusUi(
                        headline = UpdateHeadline.NEEDS_ATTENTION,
                        month = JakartaMonth(2026, 11),
                        syncError = AppError.Network(),
                    ),
                    now = Instant.parse("2026-11-24T06:26:59Z"),
                    onDismiss = {},
                    onSyncNow = {},
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.update_status_sync_retry))
            .assertIsDisplayed()
    }

    @Test
    fun `a failed category drain shows category copy and a dedicated retry, not a gmail failure`() {
        var retries = 0
        compose.setContent {
            PamTheme {
                UpdateStatusSheet(
                    status = UpdateStatusUi(
                        headline = UpdateHeadline.NEEDS_ATTENTION,
                        categoryPhase = com.pam.recap.domain.model.CategoryQueuePhase.NEEDS_ATTENTION,
                        attention = listOf(
                            AttentionItem("permission_required", AttentionItem.Scope.CATEGORIES),
                        ),
                    ),
                    now = Instant.parse("2026-11-24T06:26:59Z"),
                    onDismiss = {},
                    onRetryCategories = { retries++ },
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()

        val categoryLine = context.getString(
            R.string.update_status_attention_categories,
            context.getString(R.string.update_status_reason_category_permission),
        )
        compose.onNodeWithText(categoryLine).assertIsDisplayed()
        compose.onNodeWithText(
            context.getString(
                R.string.update_status_attention_categories,
                context.getString(R.string.update_status_reason_permission),
            ),
        ).assertDoesNotExist()

        compose.onNodeWithText(context.getString(R.string.update_status_category_retry))
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `the category action is an honest status check with the next due window`() {
        val due = Instant.parse("2026-11-24T08:00:00Z")
        compose.setContent {
            PamTheme {
                UpdateStatusSheet(
                    status = UpdateStatusUi(
                        headline = UpdateHeadline.NEEDS_ATTENTION,
                        categoryPhase = com.pam.recap.domain.model.CategoryQueuePhase.WAITING,
                        categoryNextDueAt = due,
                        attention = listOf(
                            AttentionItem("budget_exhausted", AttentionItem.Scope.CATEGORIES),
                        ),
                    ),
                    now = Instant.parse("2026-11-24T06:26:59Z"),
                    onDismiss = {},
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()

        compose.onNodeWithText(context.getString(R.string.update_status_category_retry))
            .assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.update_status_category_retry_hint))
            .assertIsDisplayed()
        compose.onNodeWithText(
            context.getString(
                R.string.update_status_category_next_due,
                PamDateFormat.time(due),
            ),
        ).assertIsDisplayed()
    }

    @Test
    fun `a past next due is not shown as a scheduled category round`() {
        val due = Instant.parse("2026-11-24T05:00:00Z")
        compose.setContent {
            PamTheme {
                UpdateStatusSheet(
                    status = UpdateStatusUi(
                        headline = UpdateHeadline.NEEDS_ATTENTION,
                        categoryPhase = com.pam.recap.domain.model.CategoryQueuePhase.NEEDS_ATTENTION,
                        categoryNextDueAt = due,
                        attention = listOf(
                            AttentionItem("network", AttentionItem.Scope.CATEGORIES),
                        ),
                    ),
                    now = Instant.parse("2026-11-24T06:26:59Z"),
                    onDismiss = {},
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()

        compose.onNodeWithText(
            context.getString(
                R.string.update_status_category_next_due,
                PamDateFormat.time(due),
            ),
        ).assertDoesNotExist()
    }

    @Test
    fun `a transaction failure does not offer the category retry`() {
        compose.setContent {
            PamTheme {
                UpdateStatusSheet(
                    status = UpdateStatusUi(
                        headline = UpdateHeadline.NEEDS_ATTENTION,
                        attention = listOf(
                            AttentionItem("permission_required", AttentionItem.Scope.TRANSACTIONS),
                        ),
                    ),
                    now = Instant.parse("2026-11-24T06:26:59Z"),
                    onDismiss = {},
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()

        compose.onNodeWithText(context.getString(R.string.update_status_category_retry))
            .assertDoesNotExist()
    }

    @Test
    fun `the sheet explains the rolling year and the partial boundary month`() {
        compose.setContent {
            PamTheme {
                UpdateStatusSheet(
                    status = UpdateStatusUi(
                        headline = UpdateHeadline.SUCCEEDED,
                        month = JakartaMonth(2026, 11),
                        lastSuccessAt = Instant.parse("2026-11-24T02:00:00Z"),
                    ),
                    now = Instant.parse("2026-11-24T06:26:59Z"),
                    onDismiss = {},
                    onSyncNow = {},
                    retention = RetentionWindow.of(Instant.parse("2026-11-24T06:26:59Z")),
                )
            }
        }

        compose.onNodeWithText(
            context.getString(
                R.string.update_status_retention_window,
                "November 2025",
                "November 2026",
            ),
        ).assertIsDisplayed()
        compose.onNodeWithText(
            context.getString(R.string.update_status_retention_partial, "November 2025"),
        ).assertIsDisplayed()
    }

    @Test
    fun `the sheet survives two hundred percent text on a 360 dp screen`() {
        compose.setContent {
            PamTheme {
                CompositionLocalProvider(
                    LocalDensity provides Density(density = 2.75f, fontScale = 2f),
                ) {
                    UpdateStatusSheet(
                        status = UpdateStatusUi(
                            headline = UpdateHeadline.FETCHING,
                            month = JakartaMonth(2026, 11),
                            syncRunning = true,
                            pagesProcessed = 2,
                            pagesExpected = 5,
                        ),
                        now = Instant.parse("2026-11-24T06:26:59Z"),
                        onDismiss = {},
                        onSyncNow = {},
                        retention = RetentionWindow.of(Instant.parse("2026-11-24T06:26:59Z")),
                    )
                }
            }
        }

        compose.onNodeWithText(context.getString(R.string.update_status_title)).assertIsDisplayed()
        compose.onNodeWithText(
            context.getString(R.string.update_status_sync_progress, 2, 5),
        ).assertIsDisplayed()
    }
}
