package com.pam.recap.ui.widget

import android.annotation.SuppressLint

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.AppWidgetId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.pam.recap.R
import com.pam.recap.core.money.IdrFormatter
import com.pam.recap.core.money.Money
import com.pam.recap.core.money.PercentChange
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.core.time.SystemClockProvider
import com.pam.recap.data.widget.WidgetBank
import com.pam.recap.data.widget.WidgetSnapshot
import com.pam.recap.data.widget.WidgetSnapshotStatus
import com.pam.recap.data.widget.WidgetSnapshotStore
import com.pam.recap.domain.repository.SessionRepository
import com.pam.recap.ui.theme.Canvas
import com.pam.recap.ui.theme.Lime
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkMuted
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.toLocalDateTime

/**
 * CR-010 W-01..W-03 + R-07: Glance summary widget, responsive between the launcher's 2x2 and 4x2
 * cells.
 *
 * 2x2 shows the bank name and the signed net cash flow only. 4x2 adds the WIB month, gross outflow,
 * gross inflow and the previous-month comparison when that month is comparable. One bank per
 * widget; each snapshot is owner/bank/month scoped, so a different bank or period, or a signed-out
 * account, is shown as loading rather than as stale data.
 */
@SuppressLint("RestrictedApi")
open class PamSummaryWidget(
    private val layout: WidgetLayout = WidgetLayout.RESPONSIVE,
) : GlanceAppWidget() {

    /**
     * The default provider stays responsive so the existing 2x2 placement keeps rendering exactly
     * as before. [PamSummaryWidget4x2] uses a fixed wide layout because MIUI does not expose a
     * resize handle, so the launcher picker must offer the 4x2 form directly.
     */
    override val sizeMode: SizeMode = when (layout) {
        WidgetLayout.RESPONSIVE -> SizeMode.Responsive(RESPONSIVE_SIZES)
        WidgetLayout.WIDE -> SizeMode.Single
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java,
        )
        val session = entryPoint.sessions().current()
        val currentMonth = SystemClockProvider().currentMonth()
        val appWidgetId = (id as? AppWidgetId)?.appWidgetId
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val bank = entryPoint.store().widgetBank(appWidgetId)
        val snapshot = entryPoint.store().read(bank)
        val state = resolve(session?.ownerId, bank, currentMonth.id(), snapshot)
        val strings = WidgetStrings(
            bank = bank.displayName,
            month = monthLabel(currentMonth),
            loggedOut = context.getString(R.string.widget_logged_out),
            loading = context.getString(R.string.widget_loading),
            empty = context.getString(R.string.widget_empty),
            error = context.getString(R.string.widget_error),
            net = context.getString(R.string.widget_net),
            inflow = context.getString(R.string.widget_inflow),
            outflow = context.getString(R.string.widget_outflow),
            comparison = comparisonLabel(context, state),
            updated = { context.getString(R.string.widget_updated, it) },
        )

        provideContent {
            val size = LocalSize.current
            val content = WidgetContent(
                context = context,
                state = state,
                strings = strings,
                bank = bank,
                monthId = currentMonth.id(),
                appWidgetId = appWidgetId,
                compact = widgetCompact(layout, size.width),
            )
            content
        }
    }

    private fun resolve(
        ownerId: String?,
        bank: WidgetBank,
        currentMonthId: String,
        snapshot: WidgetSnapshot?,
    ): SummaryState {
        if (ownerId == null) return SummaryState.LoggedOut
        if (snapshot == null || snapshot.ownerId != ownerId) return SummaryState.Loading
        if (snapshot.bank != bank) return SummaryState.Loading
        if (snapshot.monthId != currentMonthId) return SummaryState.Loading
        return when (snapshot.status) {
            WidgetSnapshotStatus.LOADING -> SummaryState.Loading
            WidgetSnapshotStatus.ERROR -> SummaryState.Error
            WidgetSnapshotStatus.EMPTY -> SummaryState.Empty
            WidgetSnapshotStatus.OFFLINE -> {
                val amounts = snapshot.amountsOrNull() ?: return SummaryState.Error
                SummaryState.Offline(
                    monthLabel = monthLabel(snapshot.monthId),
                    updatedLabel = snapshot.updatedAtEpochMs?.let(::updatedAtLabel),
                    amounts = amounts,
                )
            }
            WidgetSnapshotStatus.AVAILABLE -> {
                val amounts = snapshot.amountsOrNull() ?: return SummaryState.Loading
                SummaryState.Available(
                    monthLabel = monthLabel(snapshot.monthId),
                    amounts = amounts,
                )
            }
        }
    }

    private fun monthLabel(month: JakartaMonth): String = month.label(Locale.forLanguageTag("id-ID"))

    private fun monthLabel(monthId: String): String =
        JakartaMonth.parse(monthId)?.let(::monthLabel) ?: monthId

    private fun updatedAtLabel(epochMs: Long): String {
        val local = Instant.fromEpochMilliseconds(epochMs)
            .toLocalDateTime(JakartaMonth.ZONE)
        return "%02d.%02d".format(local.hour, local.minute)
    }

    /** FR-100: only a comparable previous month yields a comparison line. */
    private fun comparisonLabel(context: Context, state: SummaryState): String? {
        val amounts = when (state) {
            is SummaryState.Available -> state.amounts
            is SummaryState.Offline -> state.amounts
            else -> null
        } ?: return null
        val previous = amounts.previousOutflowMinor ?: return null
        val change = PercentChange.of(Money(amounts.outflowMinor), Money(previous))
        val value = change as? PercentChange.Value ?: return null
        val points = abs(value.percent).roundToInt()
        val percent = context.getString(
            if (value.isDecrease) R.string.percent_decrease else R.string.percent_increase,
            points,
        )
        return context.getString(R.string.widget_comparison, percent)
    }

    private data class WidgetStrings(
        val bank: String,
        val month: String,
        val loggedOut: String,
        val loading: String,
        val empty: String,
        val error: String,
        val net: String,
        val inflow: String,
        val outflow: String,
        val comparison: String?,
        val updated: (String) -> String,
    )

    private data class WidgetAmounts(
        val inflowMinor: Long,
        val outflowMinor: Long,
        val netMinor: Long,
        val previousOutflowMinor: Long?,
    )

    private fun WidgetSnapshot.amountsOrNull(): WidgetAmounts? {
        val inflow = grossInflowMinor ?: return null
        val outflow = grossOutflowMinor ?: return null
        val net = netCashFlowMinor ?: return null
        return WidgetAmounts(inflow, outflow, net, previousOutflowMinor)
    }

    private sealed interface SummaryState {
        data object LoggedOut : SummaryState
        data object Loading : SummaryState
        data object Empty : SummaryState
        data object Error : SummaryState
        data class Available(val monthLabel: String, val amounts: WidgetAmounts) : SummaryState
        data class Offline(
            val monthLabel: String,
            val updatedLabel: String?,
            val amounts: WidgetAmounts,
        ) : SummaryState
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        state: SummaryState,
        strings: WidgetStrings,
        bank: WidgetBank,
        monthId: String,
        appWidgetId: Int,
        compact: Boolean,
    ) {
        val openIntent = WidgetIntents.overviewIntent(context, bank, monthId, appWidgetId)
        val description = when (state) {
            SummaryState.LoggedOut -> strings.loggedOut
            SummaryState.Loading -> strings.loading
            SummaryState.Empty -> "${strings.bank} · ${strings.month} · ${strings.empty}"
            SummaryState.Error -> strings.error
            is SummaryState.Available -> if (compact) {
                "${strings.bank} · ${strings.net} ${signedWidgetAmount(state.amounts.netMinor)}"
            } else {
                "${strings.bank} · ${state.monthLabel} · " +
                    "${strings.outflow} ${widgetAmount(state.amounts.outflowMinor)} · " +
                    "${strings.inflow} ${widgetAmount(state.amounts.inflowMinor)} · " +
                    "${strings.net} ${signedWidgetAmount(state.amounts.netMinor)}"
            }
            is SummaryState.Offline -> if (compact) {
                "${strings.bank} · ${strings.net} ${signedWidgetAmount(state.amounts.netMinor)}"
            } else {
                "${strings.bank} · ${state.monthLabel} · " +
                    "${strings.outflow} ${widgetAmount(state.amounts.outflowMinor)} · " +
                    "${strings.inflow} ${widgetAmount(state.amounts.inflowMinor)} · " +
                    "${strings.net} ${signedWidgetAmount(state.amounts.netMinor)}"
            }
        }
        Box(
            modifier = GlanceModifier.fillMaxSize()
                .background(ColorProvider(Canvas))
                .cornerRadius(22.dp)
                .padding(14.dp)
                .semantics { contentDescription = description }
                .clickable(actionStartActivity(openIntent)),
        ) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Box(modifier = GlanceModifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Box(
                            modifier = GlanceModifier.size(8.dp)
                                .background(ColorProvider(Lime))
                                .cornerRadius(4.dp),
                        ) {}
                        Spacer(modifier = GlanceModifier.width(7.dp))
                        Text(
                            text = strings.bank,
                            style = TextStyle(
                                color = ColorProvider(OnInk),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                    if (!compact) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Horizontal.End,
                        ) {
                            Text(
                                text = (state as? SummaryState.Available)?.monthLabel
                                    ?: (state as? SummaryState.Offline)?.monthLabel
                                    ?: strings.month,
                                style = TextStyle(
                                    color = ColorProvider(OnInkMuted),
                                    fontSize = 11.sp,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(modifier = GlanceModifier.height(if (compact) 8.dp else 5.dp))
                when (state) {
                    SummaryState.LoggedOut -> StateCopy(strings.loggedOut)
                    SummaryState.Loading -> StateCopy(strings.loading)
                    SummaryState.Empty -> StateCopy(strings.empty)
                    SummaryState.Error -> StateCopy(strings.error, emphasis = true)
                    is SummaryState.Available -> AmountsCopy(
                        amounts = state.amounts,
                        strings = strings,
                        compact = compact,
                        updatedLabel = null,
                    )
                    is SummaryState.Offline -> AmountsCopy(
                        amounts = state.amounts,
                        strings = strings,
                        compact = compact,
                        updatedLabel = state.updatedLabel,
                    )
                }
            }
        }
    }

    /**
     * 2x2 renders only the bank header and the signed net (R-07). 4x2 adds gross out/in and the
     * comparison; the offline timestamp stays a small caption so retained data is never mistaken
     * for fresh data (FR-102).
     */
    @Composable
    private fun AmountsCopy(
        amounts: WidgetAmounts,
        strings: WidgetStrings,
        compact: Boolean,
        updatedLabel: String?,
    ) {
        if (compact) {
            val netText = signedWidgetAmount(amounts.netMinor)
            Text(
                text = netText,
                style = TextStyle(
                    color = ColorProvider(OnInk),
                    // 2x2 is 144 dp wide; keep long monthly nets inside the card instead of
                    // clipping the only figure R-07 requires there.
                    fontSize = when {
                        netText.length >= 15 -> 15.sp
                        netText.length >= 12 -> 18.sp
                        else -> 24.sp
                    },
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            if (updatedLabel != null) {
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = strings.updated(updatedLabel),
                    style = TextStyle(color = ColorProvider(OnInkMuted), fontSize = 10.sp),
                    maxLines = 1,
                )
            }
            return
        }

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = strings.outflow,
                    style = TextStyle(color = ColorProvider(OnInkMuted), fontSize = 10.sp),
                    maxLines = 1,
                )
                Text(
                    text = widgetAmount(amounts.outflowMinor),
                    style = TextStyle(
                        color = ColorProvider(OnInk),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = strings.inflow,
                    style = TextStyle(color = ColorProvider(OnInkMuted), fontSize = 10.sp),
                    maxLines = 1,
                )
                Text(
                    text = widgetAmount(amounts.inflowMinor),
                    style = TextStyle(
                        color = ColorProvider(OnInk),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        Row(verticalAlignment = Alignment.Vertical.Bottom) {
            Text(
                text = strings.net,
                style = TextStyle(color = ColorProvider(OnInkMuted), fontSize = 10.sp),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = signedWidgetAmount(amounts.netMinor),
                style = TextStyle(
                    color = ColorProvider(OnInk),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
        if (strings.comparison != null && updatedLabel == null) {
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = strings.comparison,
                style = TextStyle(color = ColorProvider(OnInkMuted), fontSize = 10.sp),
                maxLines = 1,
            )
        }
        if (updatedLabel != null) {
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = strings.updated(updatedLabel),
                style = TextStyle(color = ColorProvider(OnInkMuted), fontSize = 9.sp),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun StateCopy(text: String, emphasis: Boolean = false) {
        Text(
            text = text,
            style = TextStyle(
                color = ColorProvider(if (emphasis) OnInk else OnInkMuted),
                fontSize = 13.sp,
                fontWeight = if (emphasis) FontWeight.Medium else FontWeight.Normal,
            ),
            maxLines = 2,
        )
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun sessions(): SessionRepository
        fun store(): WidgetSnapshotStore
    }
}

/** The 2x2 provider keeps its original responsive content; the wide provider is fixed 4x2. */
enum class WidgetLayout { RESPONSIVE, WIDE }

/**
 * The launcher can report a size below 220 dp for a fixed wide widget. The wide provider must still
 * render the month and gross figures, so only the responsive (2x2) provider may collapse.
 */
internal fun widgetCompact(layout: WidgetLayout, width: Dp): Boolean =
    layout == WidgetLayout.RESPONSIVE && width < 220.dp

private val RESPONSIVE_SIZES = setOf(
    DpSize(144.dp, 144.dp), // 2x2
    DpSize(250.dp, 124.dp), // 4x2
    DpSize(320.dp, 140.dp), // wider launchers
)

/**
 * Separate picker entry for launchers that cannot resize a widget (MIUI 13). It uses the same
 * rendering, bank choice and owner-scoped snapshot as [PamSummaryWidget]; only the size mode and
 * the content density differ.
 */
class PamSummaryWidget4x2 : PamSummaryWidget(WidgetLayout.WIDE)

/** Small indirection so the receiver/updater do not duplicate manager wiring. */
@Singleton
class PamWidgetRefresher @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
) : com.pam.recap.data.widget.WidgetRefresher {
    override suspend fun refreshAll() {
        val manager = GlanceAppWidgetManager(context)
        refresh(manager, PamSummaryWidget::class.java, PamSummaryWidget())
        refresh(manager, PamSummaryWidget4x2::class.java, PamSummaryWidget4x2())
    }

    private suspend fun refresh(
        manager: GlanceAppWidgetManager,
        provider: Class<out GlanceAppWidget>,
        widget: GlanceAppWidget,
    ) {
        manager.getGlanceIds(provider).forEach { id -> widget.update(context, id) }
    }
}

/** Widget tap contract; MainActivity validates the session before emitting a nav target. */
object WidgetIntents {
    const val ACTION_OPEN_OVERVIEW = "com.pam.recap.action.OPEN_WIDGET_OVERVIEW"
    const val EXTRA_BANK = "com.pam.recap.extra.WIDGET_BANK"
    const val EXTRA_MONTH = "com.pam.recap.extra.WIDGET_MONTH"

    private const val URI_SCHEME = "pam"
    private const val URI_HOST = "widget"
    private const val URI_PATH = "overview"
    private const val PARAM_BANK = "bank"
    private const val PARAM_MONTH = "month"

    /** A validated widget tap: the scoped bank key and the WIB month shown at tap time. */
    data class Tap(val bank: String?, val monthId: String?)

    /** One bank and the WIB month shown at tap time; MainActivity re-checks the session first. */
    fun overviewIntent(
        context: Context,
        bank: WidgetBank,
        monthId: String,
        appWidgetId: Int,
    ): android.content.Intent =
        android.content.Intent(context, com.pam.recap.MainActivity::class.java).apply {
            action = ACTION_OPEN_OVERVIEW
            putExtra(EXTRA_BANK, bank.id)
            putExtra(EXTRA_MONTH, monthId)
            // A launcher can rebuild a cold-launch intent from the component and keep only the
            // data URI (extras are not part of an intent filter match). The same scope therefore
            // also travels in the URI so a cold tap cannot silently lose bank/month. `host` is
            // "widget", never "gmail", so the Gmail callback gate ignores it.
            //
            // The per-instance id is part of the URI on purpose: Glance builds the click
            // PendingIntent with a constant request code and PendingIntent identity ignores
            // extras. With several widget instances (2x2 and 4x2, different banks) they all
            // shared one PendingIntent and a Jago tap could deliver another instance's Mandiri
            // scope (Xiaomi, 5 Dec 2026). A distinct data URI gives each instance its own.
            data = android.net.Uri.Builder()
                .scheme(URI_SCHEME)
                .authority(URI_HOST)
                .appendPath(appWidgetId.toString())
                .appendPath(URI_PATH)
                .appendQueryParameter(PARAM_BANK, bank.id)
                .appendQueryParameter(PARAM_MONTH, monthId)
                .build()
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

    /**
     * Reads the tap scope, preferring extras and falling back to the data URI. Returns null when
     * the intent is not a widget tap, so MainActivity's notification branch stays untouched.
     */
    fun readTap(intent: android.content.Intent?): Tap? {
        if (intent?.action != ACTION_OPEN_OVERVIEW) return null
        val extraBank = intent.getStringExtra(EXTRA_BANK)
        val extraMonth = intent.getStringExtra(EXTRA_MONTH)
        if (extraBank != null && extraMonth != null) return Tap(extraBank, extraMonth)
        val data = intent.data ?: return Tap(extraBank, extraMonth)
        if (data.scheme != URI_SCHEME || data.host != URI_HOST) {
            return Tap(extraBank, extraMonth)
        }
        return Tap(
            bank = extraBank ?: data.getQueryParameter(PARAM_BANK),
            monthId = extraMonth ?: data.getQueryParameter(PARAM_MONTH),
        )
    }
}

/** `+Rp…` / `−Rp…`; zero has no sign so "Rp0" never reads as a direction (R-07/AC10). */
internal fun signedWidgetAmount(minor: Long): String {
    val amount = IdrFormatter.format(Money(abs(minor)))
    return when {
        minor > 0L -> "+$amount"
        minor < 0L -> "−$amount"
        else -> amount
    }
}

/**
 * Gross outflow and inflow are magnitudes, not signed movements. Rendering "Keluar +Rp…" reads
 * like money coming in; only the net cash flow may carry a sign (R-07).
 */
internal fun widgetAmount(minor: Long): String =
    IdrFormatter.format(Money(abs(minor)))
