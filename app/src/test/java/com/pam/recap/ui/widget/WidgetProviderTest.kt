package com.pam.recap.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Xml
import androidx.glance.appwidget.SizeMode
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.MainActivity
import com.pam.recap.R
import com.pam.recap.data.widget.WidgetBank
import com.pam.recap.data.widget.WidgetSnapshotStore
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The 4x2 provider is a separate picker entry because MIUI 13 cannot resize a widget. These tests
 * pin the platform metadata, the receiver wiring, the per-instance bank choice and the tap contract
 * so adding 4x2 cannot silently change the existing 2x2 entry.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetProviderTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `four by two provider declares a wide fixed widget`() {
        val attributes = providerAttributes(R.xml.pam_summary_widget_4x2_info)

        assertEquals(250f, dimensionDp(attributes.getValue("minWidth")))
        assertEquals(110f, dimensionDp(attributes.getValue("minHeight")))
        assertEquals("4", attributes["targetCellWidth"])
        assertEquals("2", attributes["targetCellHeight"])
        // The framework exposes this enum as its numeric flag (0 = none).
        assertTrue(attributes.getValue("resizeMode") in setOf("none", "0x0"))
        assertEquals(
            "com.pam.recap.ui.widget.WidgetConfigActivity",
            attributes["configure"],
        )
    }

    @Test
    fun `two by two provider keeps its responsive geometry`() {
        val attributes = providerAttributes(R.xml.pam_summary_widget_info)

        assertEquals(144f, dimensionDp(attributes.getValue("minWidth")))
        assertEquals(144f, dimensionDp(attributes.getValue("minHeight")))
        assertEquals("2", attributes["targetCellWidth"])
        assertEquals("2", attributes["targetCellHeight"])
        // 0x3 = horizontal|vertical, which is how the framework exposes the enum.
        assertTrue(attributes.getValue("resizeMode") in setOf("horizontal|vertical", "0x3"))
    }

    @Test
    fun `four by two receiver renders the wide variant`() {
        val receiver = PamSummaryWidget4x2Receiver()

        assertTrue(receiver.glanceAppWidget is PamSummaryWidget4x2)
        assertEquals(SizeMode.Single, receiver.glanceAppWidget.sizeMode)
    }

    @Test
    fun `two by two receiver keeps the responsive variant`() {
        val receiver = PamSummaryWidgetReceiver()
        val sizeMode = receiver.glanceAppWidget.sizeMode

        assertTrue(receiver.glanceAppWidget is PamSummaryWidget)
        assertTrue(sizeMode is SizeMode.Responsive)
        assertTrue((sizeMode as SizeMode.Responsive).sizes.contains(androidx.compose.ui.unit.DpSize(144.dp, 144.dp)))
        assertTrue(sizeMode.sizes.contains(androidx.compose.ui.unit.DpSize(250.dp, 124.dp)))
    }

    @Test
    fun `manifest declares both providers and the shared configure activity`() {
        val manager = context.packageManager
        listOf(
            PamSummaryWidgetReceiver::class.java,
            PamSummaryWidget4x2Receiver::class.java,
        ).forEach { receiverClass ->
            val info = manager.getReceiverInfo(
                ComponentName(context, receiverClass),
                PackageManager.GET_META_DATA,
            )
            assertFalse("widget receiver must not be exported", info.exported)
            assertTrue(
                "widget receiver must declare its provider metadata",
                info.metaData?.containsKey("android.appwidget.provider") == true,
            )
        }

        val configure = manager.getActivityInfo(
            ComponentName(context, WidgetConfigActivity::class.java),
            PackageManager.GET_META_DATA,
        )
        assertTrue(configure.exported)
    }

    @Test
    fun `four by two has its own picker label and description`() {
        val label = context.getString(R.string.widget_4x2_label)
        assertTrue(label.contains("4x2"))
        assertTrue(context.getString(R.string.widget_4x2_description).isNotBlank())
        assertTrue(label != context.getString(R.string.widget_description))
    }

    @Test
    fun `each provider instance keeps its own bank`() {
        val store = WidgetSnapshotStore(context)
        store.clearAllForTest()
        store.saveWidgetBank(101, WidgetBank.MANDIRI)
        store.saveWidgetBank(202, WidgetBank.JAGO)

        assertEquals(WidgetBank.MANDIRI, store.widgetBank(101))
        assertEquals(WidgetBank.JAGO, store.widgetBank(202))
        assertEquals(WidgetBank.MANDIRI, store.widgetBank(303))
        store.clearAllForTest()
    }

    @Test
    fun `configured instance resolves the layout that owns its provider`() {
        assertEquals(
            PamSummaryWidget4x2::class.java,
            widgetForProvider(PamSummaryWidget4x2Receiver::class.java.name)::class.java,
        )
        assertEquals(
            PamSummaryWidget::class.java,
            widgetForProvider(PamSummaryWidgetReceiver::class.java.name)::class.java,
        )
        assertEquals(
            PamSummaryWidget::class.java,
            widgetForProvider(null)::class.java,
        )
    }

    @Test
    fun `tap opens Ringkasan for the configured bank and month`() {
        val intent = WidgetIntents.overviewIntent(context, WidgetBank.BRI, "2026-12", 101)

        assertEquals(WidgetIntents.ACTION_OPEN_OVERVIEW, intent.action)
        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(WidgetBank.BRI.id, intent.getStringExtra(WidgetIntents.EXTRA_BANK))
        assertEquals("2026-12", intent.getStringExtra(WidgetIntents.EXTRA_MONTH))
        assertEquals("pam://widget/101/overview?bank=bri&month=2026-12", intent.dataString)
        assertEquals(
            WidgetIntents.Tap(bank = "bri", monthId = "2026-12"),
            WidgetIntents.readTap(intent),
        )
        assertTrue(intent.flags and android.content.Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertTrue(intent.flags and android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP != 0)
    }

    @Test
    fun `each widget instance gets its own PendingIntent identity`() {
        // Glance builds the click PendingIntent with a constant request code and PendingIntent
        // identity ignores extras. Without a per-instance URI, a Jago widget delivered another
        // instance's Mandiri scope (Xiaomi, 5 Dec 2026).
        val jago = WidgetIntents.overviewIntent(context, WidgetBank.JAGO, "2026-12", 101)
        val mandiri = WidgetIntents.overviewIntent(context, WidgetBank.MANDIRI, "2026-12", 102)

        assertNotEquals(jago.dataString, mandiri.dataString)
        assertEquals(
            WidgetIntents.Tap(bank = "jago", monthId = "2026-12"),
            WidgetIntents.readTap(jago),
        )
        assertEquals(
            WidgetIntents.Tap(bank = "mandiri", monthId = "2026-12"),
            WidgetIntents.readTap(mandiri),
        )
    }

    @Test
    fun `tap scope survives a cold launch that lost the extras`() {
        // A launcher may rebuild a cold intent from the component and keep only the URI.
        val intent = WidgetIntents.overviewIntent(context, WidgetBank.JAGO, "2026-12", 101).apply {
            removeExtra(WidgetIntents.EXTRA_BANK)
            removeExtra(WidgetIntents.EXTRA_MONTH)
        }

        assertEquals(
            WidgetIntents.Tap(bank = "jago", monthId = "2026-12"),
            WidgetIntents.readTap(intent),
        )
    }

    @Test
    fun `a partial extras bundle falls back to the URI for the missing field`() {
        val intent = WidgetIntents.overviewIntent(context, WidgetBank.MANDIRI, "2026-11", 102).apply {
            removeExtra(WidgetIntents.EXTRA_MONTH)
        }

        assertEquals(
            WidgetIntents.Tap(bank = "mandiri", monthId = "2026-11"),
            WidgetIntents.readTap(intent),
        )
    }

    @Test
    fun `non-widget intents are not read as widget taps`() {
        assertNull(WidgetIntents.readTap(null))
        assertNull(
            WidgetIntents.readTap(
                android.content.Intent(context, MainActivity::class.java).apply {
                    action = android.content.Intent.ACTION_VIEW
                    data = android.net.Uri.parse("pam://widget/overview?bank=jago&month=2026-12")
                },
            ),
        )
    }

    @Test
    fun `gross flows are magnitudes and only net is signed`() {
        // "Keluar +Rp…" reads like an inflow; the UAT found it on the 4x2 widget.
        assertEquals("Rp1.310.500", widgetAmount(131_050_000))
        assertEquals("Rp0", widgetAmount(0))
        assertEquals("+Rp1.310.500", signedWidgetAmount(131_050_000))
        assertEquals("−Rp1.310.500", signedWidgetAmount(-131_050_000))
    }

    @Test
    fun `wide layout never collapses to the two by two copy`() {
        assertTrue(widgetCompact(WidgetLayout.RESPONSIVE, 144.dp))
        assertFalse(widgetCompact(WidgetLayout.RESPONSIVE, 250.dp))
        assertFalse(widgetCompact(WidgetLayout.WIDE, 144.dp))
        assertFalse(widgetCompact(WidgetLayout.WIDE, 250.dp))
    }

    /** Robolectric renders dimension resources as `250.0dip`; compare the numeric dp value. */
    private fun dimensionDp(value: String): Float =
        value.removeSuffix("dip").removeSuffix("dp").toFloat()

    private fun providerAttributes(resourceId: Int): Map<String, String> {
        val parser = context.resources.getXml(resourceId)
        val attributes = Xml.asAttributeSet(parser)
        while (parser.next() != org.xmlpull.v1.XmlPullParser.START_TAG) {
            // Advance to <appwidget-provider>.
        }
        return listOf(
            "minWidth",
            "minHeight",
            "targetCellWidth",
            "targetCellHeight",
            "resizeMode",
            "configure",
        ).associateWith { name ->
            attributes.getAttributeValue("http://schemas.android.com/apk/res/android", name)
        }
    }
}
