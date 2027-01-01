package com.pam.recap.ui.widget

/** Launcher receiver for the 2x2/4x2 PAM summary widget. */
class PamSummaryWidgetReceiver : SummaryWidgetReceiver() {
    override val glanceAppWidget: SummaryWidgetHost = PamSummaryWidget()
}
