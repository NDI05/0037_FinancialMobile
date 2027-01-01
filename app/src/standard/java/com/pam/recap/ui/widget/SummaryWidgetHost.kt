package com.pam.recap.ui.widget

import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.appwidget.AppWidgetId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent

typealias SummaryWidgetReceiver = GlanceAppWidgetReceiver

@SuppressLint("RestrictedApi")
abstract class SummaryWidgetHost : GlanceAppWidget() {
    abstract suspend fun contentFor(context: Context, appWidgetId: Int): @Composable () -> Unit

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val widgetId = (id as? AppWidgetId)?.appWidgetId ?: AppWidgetManager.INVALID_APPWIDGET_ID
        provideContent(contentFor(context, widgetId))
    }

    suspend fun renderInstance(context: Context, id: Int) = update(context, AppWidgetId(id))
}

internal suspend fun refreshSummaryWidgets(context: Context) {
    val manager = GlanceAppWidgetManager(context)
    for (widget in listOf(PamSummaryWidget(), PamSummaryWidget4x2())) {
        manager.getGlanceIds(widget.javaClass).forEach { id -> widget.update(context, id) }
    }
}
