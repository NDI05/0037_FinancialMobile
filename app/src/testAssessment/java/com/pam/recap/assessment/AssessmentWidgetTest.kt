package com.pam.recap.assessment

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.data.widget.WidgetBank
import com.pam.recap.data.widget.WidgetSnapshot
import com.pam.recap.data.widget.WidgetSnapshotStatus
import com.pam.recap.ui.widget.PamSummaryWidget
import com.pam.recap.ui.widget.WidgetLayout
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssessmentWidgetTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val snapshot = WidgetSnapshot(
        "owner", WidgetBank.JAGO, "2026-12", 2, WidgetSnapshotStatus.AVAILABLE,
        1L, true, grossInflowMinor = 50000, grossOutflowMinor = 10000, netCashFlowMinor = 40000,
    )

    private fun labels(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { labels(view.getChildAt(it)) }
        else -> emptyList()
    }

    @Test fun bothSizesRenderWithoutWorkManagerAndRespectOwner() = runBlocking {
        for (layout in WidgetLayout.entries) {
            var owner = "owner"
            val widget = object : PamSummaryWidget(layout) {
                override suspend fun contentFor(context: Context, appWidgetId: Int): @Composable () -> Unit =
                    snapshotContent(context, appWidgetId, owner, WidgetBank.JAGO, JakartaMonth(2026, 12), snapshot)
            }
            suspend fun render(): String {
                val views = widget.composeInstance(context, 42, Bundle())
                return labels(views.apply(context, FrameLayout(context))).joinToString(" ")
            }
            val visible = render()
            assertTrue(visible, visible.contains("Jago") && visible.contains("400"))
            if (layout == WidgetLayout.WIDE) assertTrue(visible, visible.contains("500") && visible.contains("100"))
            else assertFalse(visible, visible.contains("500") || visible.contains("100"))
            owner = "different"
            val hidden = render()
            assertFalse(hidden, hidden.contains("400") || hidden.contains("500") || hidden.contains("100"))
        }
    }
}
