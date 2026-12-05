package com.pam.recap.ui.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * Picker entry for the fixed 4x2 summary widget.
 *
 * MIUI 13 offers only the 2x2 provider and provides no resize handle, so a separate provider is the
 * only way to place the wide layout. It shares [PamSummaryWidget] rendering, per-instance bank
 * choice, snapshots and tap routing.
 */
class PamSummaryWidget4x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PamSummaryWidget4x2()
}
