package com.pam.recap.ui.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.glance.appwidget.SizeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

// GlanceAppWidget starts WorkManager sessions (and thus Room). For assessment, render the
// same Compose content once per launcher request or foreground refresh, without a scheduler.
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
abstract class SummaryWidgetHost {
    abstract val sizeMode: SizeMode
    abstract suspend fun contentFor(context: Context, appWidgetId: Int): @Composable () -> Unit

    internal suspend fun composeInstance(context: Context, id: Int, options: Bundle): android.widget.RemoteViews {
        val wide = sizeMode == SizeMode.Single
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            .takeIf { it > 0 } ?: if (wide) 250 else 144
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            .takeIf { it > 0 } ?: if (wide) 110 else 144
        return renderer.compose(
            context.applicationContext,
            DpSize(width.dp, height.dp),
            appWidgetOptions = options,
            content = contentFor(context, id),
        ).remoteViews
    }

    suspend fun renderInstance(context: Context, id: Int) {
        // Serialize snapshot reads with publication so an older refresh cannot win after logout.
        renderLock.withLock {
            val manager = AppWidgetManager.getInstance(context)
            val options = manager.getAppWidgetOptions(id)
            manager.updateAppWidget(id, composeInstance(context, id, options))
        }
    }

    private companion object {
        val renderLock = Mutex()
        val renderer = GlanceRemoteViews()
    }
}

abstract class SummaryWidgetReceiver : AppWidgetProvider() {
    abstract val glanceAppWidget: SummaryWidgetHost

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                withTimeoutOrNull(8_000) {
                    ids.forEach { id -> renderSafely(context.applicationContext, id, glanceAppWidget) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        onUpdate(context, manager, intArrayOf(id))
    }
}

private suspend fun renderSafely(context: Context, id: Int, widget: SummaryWidgetHost) {
    try {
        widget.renderInstance(context, id)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        // Never leave another owner's amounts visible if the snapshot cannot be read.
        val empty = android.widget.RemoteViews(context.packageName, android.R.layout.simple_list_item_1)
        empty.setTextViewText(android.R.id.text1, context.getString(com.pam.recap.R.string.widget_error))
        runCatching { AppWidgetManager.getInstance(context).updateAppWidget(id, empty) }
    }
}

internal suspend fun refreshSummaryWidgets(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    for (receiver in listOf(PamSummaryWidgetReceiver::class.java, PamSummaryWidget4x2Receiver::class.java)) {
        val widget = widgetForProvider(receiver.name)
        manager.getAppWidgetIds(ComponentName(context, receiver)).forEach { id ->
            renderSafely(context, id, widget)
        }
    }
}
