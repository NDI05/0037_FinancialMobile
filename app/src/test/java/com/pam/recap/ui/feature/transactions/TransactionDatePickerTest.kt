package com.pam.recap.ui.feature.transactions

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.R
import com.pam.recap.domain.model.Category
import com.pam.recap.ui.theme.PamTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * FR-27 date picker: the strip has one clear date entry point, the picker opens in a dialog, the
 * chosen day is returned as a `LocalDate`, and the active day stays visible in a removable chip.
 */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "id-rID-w411dp-h891dp-xxhdpi")
class TransactionDatePickerTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val range = LocalDate.of(2026, 11, 1)..LocalDate.of(2026, 11, 19)

    private fun setBar(
        day: LocalDate?,
        onSelected: (LocalDate) -> Unit = {},
        onCleared: () -> Unit = {},
    ) {
        compose.setContent {
            PamTheme {
                TransactionFilterBar(
                    monthLabel = "November 2026",
                    direction = null,
                    source = null,
                    category = null,
                    day = day,
                    canGoPrevious = true,
                    canGoNext = false,
                    onPreviousMonth = {},
                    onNextMonth = {},
                    onDirectionChange = {},
                    onSourceChange = {},
                    onCategoryCleared = {},
                    onDayCleared = onCleared,
                    onClearAll = {},
                    dayRange = range,
                    onDaySelected = onSelected,
                )
            }
        }
    }

    @Test
    fun `the date chip opens a bounded picker and returns the chosen day`() {
        var picked: LocalDate? = null
        setBar(day = null, onSelected = { picked = it })

        compose.onNodeWithText(context.getString(R.string.transactions_filter_date)).performClick()
        compose.onNodeWithText(context.getString(R.string.transactions_date_picker_title))
            .assertIsDisplayed()

        // The picker starts on the last reachable day; choosing another cell must win. Date cells
        // expose their full spoken label, so match the date text instead of the bare day number.
        compose.onNodeWithText("15 November 2026", substring = true).performClick()
        compose.onNodeWithText(context.getString(R.string.action_apply)).performClick()

        assertEquals(LocalDate.of(2026, 11, 15), picked)
    }

    @Test
    fun `an active day is labelled and the removable chip clears it`() {
        var cleared = false
        val day = LocalDate.of(2026, 11, 19)
        setBar(day = day, onCleared = { cleared = true })

        val label = day.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
        compose.onNodeWithText(context.getString(R.string.transactions_filter_date_change))
            .assertIsDisplayed()
            .performClick()
        compose.onNodeWithText(context.getString(R.string.transactions_date_picker_title))
            .assertIsDisplayed()

        // Dismiss the dialog before touching the removable chip underneath it.
        compose.onNodeWithText(context.getString(R.string.action_cancel)).performClick()
        compose.onNodeWithTag(TRANSACTIONS_FILTER_STRIP_TAG)
            .performScrollToNode(hasText(label))
        compose.onNodeWithText(label).assertIsDisplayed().performClick()

        assertTrue(cleared)
    }

    @Test
    fun `confirming the day already applied keeps it instead of toggling it off`() {
        var selected: LocalDate? = null
        setBar(day = LocalDate.of(2026, 11, 19), onSelected = { selected = it })

        compose.onNodeWithText(context.getString(R.string.transactions_filter_date_change)).performClick()
        compose.onNodeWithText(context.getString(R.string.action_apply)).performClick()

        // No filter change is published, so the day survives; removal stays on the day chip.
        assertNull(selected)
    }

    @Test
    fun `the picker does not offer days outside the month`() {
        var picked: LocalDate? = null
        setBar(day = null, onSelected = { picked = it })

        compose.onNodeWithText(context.getString(R.string.transactions_filter_date)).performClick()
        // 20 November is inside the displayed month but after today (19 Nov): it must stay
        // unselectable, so confirming without another tap keeps the last reachable day.
        compose.onNodeWithText("20 November 2026", substring = true).performClick()
        compose.onNodeWithText(context.getString(R.string.action_apply)).performClick()

        assertEquals(LocalDate.of(2026, 11, 19), picked)
    }

    @Test
    fun `the source and category chips still render next to the date entry`() {
        compose.setContent {
            PamTheme {
                TransactionFilterBar(
                    monthLabel = "November 2026",
                    direction = null,
                    source = null,
                    category = Category.FOOD,
                    day = null,
                    canGoPrevious = true,
                    canGoNext = false,
                    onPreviousMonth = {},
                    onNextMonth = {},
                    onDirectionChange = {},
                    onSourceChange = {},
                    onCategoryCleared = {},
                    onDayCleared = {},
                    onClearAll = {},
                    dayRange = range,
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.transactions_filter_date)).assertIsDisplayed()
        compose.onNodeWithTag(TRANSACTIONS_FILTER_STRIP_TAG)
            .performScrollToNode(hasText(context.getString(R.string.action_remove)))
        compose.onNodeWithText(context.getString(R.string.action_remove)).assertIsDisplayed()
    }
}
