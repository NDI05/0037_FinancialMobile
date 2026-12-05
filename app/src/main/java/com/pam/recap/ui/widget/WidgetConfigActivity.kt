package com.pam.recap.ui.widget

import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import com.pam.recap.R
import com.pam.recap.data.widget.WidgetBank
import com.pam.recap.data.widget.WidgetSnapshotStore
import com.pam.recap.ui.theme.Canvas
import com.pam.recap.ui.theme.Ink
import com.pam.recap.ui.theme.Lime
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.OutlineVariant
import com.pam.recap.ui.theme.PamTheme
import com.pam.recap.ui.theme.Surface as PamSurface
import kotlinx.coroutines.launch
import androidx.glance.appwidget.AppWidgetId

/**
 * CR-010 W-01: one bank per widget. All reviewed banks are selectable because the backend now
 * exposes a bank dimension; selecting a bank stores the instance choice and the refresh fetches
 * that bank's own Ringkasan totals.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val store = WidgetSnapshotStore(this)
        val selected = store.widgetBank(appWidgetId).takeIf { it.isAvailable } ?: WidgetBank.MANDIRI

        setContent {
            PamTheme {
                WidgetConfigScreen(
                    selected = selected,
                    onConfirm = { bank ->
                        store.saveWidgetBank(appWidgetId, bank)
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(
                                AppWidgetManager.EXTRA_APPWIDGET_ID,
                                appWidgetId,
                            ),
                        )
                        lifecycleScope.launch {
                            // The first bind is not yet in Glance's receiver map, so refreshAll()
                            // alone can miss the new instance and leave the default bank on screen.
                            runCatching { updateWidgetInstance(applicationContext, appWidgetId) }
                            runCatching { PamWidgetRefresher(applicationContext).refreshAll() }
                            finish()
                        }
                    },
                    onCancel = { finish() },
                )
            }
        }
    }
}

/**
 * Picks the widget layout that owns [providerClass]. Unknown providers fall back to the 2x2
 * layout, which is the safest choice for a launcher that has not reported its component yet.
 */
internal fun widgetForProvider(providerClass: String?): PamSummaryWidget =
    if (providerClass == PamSummaryWidget4x2Receiver::class.java.name) {
        PamSummaryWidget4x2()
    } else {
        PamSummaryWidget()
    }

/**
 * Refreshes exactly the instance that was just configured. `refreshAll()` depends on Glance's
 * provider→receiver map, which is written on the first receiver callback; a brand-new widget can
 * therefore render its default bank until the next app refresh. Updating the AppWidgetId directly
 * makes the selected bank visible as soon as the config screen closes.
 */
@SuppressLint("RestrictedApi") // AppWidgetId is Glance's public wrapper for one instance id.
internal suspend fun updateWidgetInstance(context: Context, appWidgetId: Int) {
    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
    val provider = AppWidgetManager.getInstance(context)
        .getAppWidgetInfo(appWidgetId)
        ?.provider
        ?.className
    widgetForProvider(provider).update(context, AppWidgetId(appWidgetId))
}

@Composable
private fun WidgetConfigScreen(
    selected: WidgetBank,
    onConfirm: (WidgetBank) -> Unit,
    onCancel: () -> Unit,
) {
    var choice by remember { mutableStateOf(selected) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Canvas)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.widget_config_eyebrow),
            color = OnInkMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = stringResource(R.string.widget_config_title),
            color = Ink,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.widget_config_body),
            color = OnInkMuted,
            fontSize = 14.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        WidgetBank.entries.forEach { bank ->
            BankChoiceRow(
                bank = bank,
                selected = choice == bank,
                onSelect = { if (bank.isAvailable) choice = bank },
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.widget_config_preview),
            color = OnInkMuted,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onConfirm(choice) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Lime,
                contentColor = Ink,
            ),
        ) {
            Text(
                text = stringResource(R.string.widget_config_confirm),
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = stringResource(R.string.widget_config_cancel),
            color = OnInkMuted,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable(onClick = onCancel)
                .padding(10.dp),
        )
    }
}

@Composable
private fun BankChoiceRow(
    bank: WidgetBank,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val enabled = bank.isAvailable
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onSelect),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Lime.copy(alpha = 0.28f) else PamSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) Lime else OutlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bank.displayName,
                    color = if (enabled) Ink else OnInkMuted,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (enabled) {
                        stringResource(R.string.widget_config_available)
                    } else {
                        stringResource(R.string.widget_config_unavailable)
                    },
                    color = OnInkMuted,
                    fontSize = 12.sp,
                )
            }
            if (selected) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Lime,
                    modifier = Modifier.size(18.dp),
                ) {}
            }
        }
    }
}
