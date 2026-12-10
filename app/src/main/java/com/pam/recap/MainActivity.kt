package com.pam.recap

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.pam.recap.core.platform.ActivityHost
import com.pam.recap.core.util.AppLocale
import com.pam.recap.ui.navigation.PamNavHost
import com.pam.recap.ui.theme.Ink
import com.pam.recap.BuildConfig
import com.pam.recap.ui.theme.PamTheme
import androidx.lifecycle.lifecycleScope
import com.pam.recap.data.notification.PamPendingNavigation
import com.pam.recap.data.notification.PamPendingTarget
import com.pam.recap.data.notification.TransactionNotificationIntents
import com.pam.recap.data.widget.HomeSurfaceCoordinator
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.repository.ServerFinanceRepository
import com.pam.recap.domain.repository.TransactionRepository
import com.pam.recap.ui.widget.WidgetIntents
import com.pam.recap.domain.repository.AutoCategoryScheduler
import com.pam.recap.domain.repository.AutoSyncScheduler
import com.pam.recap.domain.repository.GmailLinkRepository
import com.pam.recap.domain.repository.SessionRepository
import com.pam.recap.domain.usecase.AutoCategoryUseCase
import com.pam.recap.domain.model.GmailLinkResult
import com.pam.recap.ui.feature.gmail.GmailLinkIntentGate
import com.pam.recap.domain.usecase.IncrementalSyncUseCase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Single-activity host for the Compose navigation graph.
 *
 * CR-001/Fase 2 removed the Google hooks ([ActivityHolder] and the Activity-result forwarder); the
 * account flow is pure Compose + HTTP. `FLAG_SECURE` stays on so the recap never appears in the
 * recents thumbnail (NFR-16).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** Result of `pam://gmail/connected…`, consumed by the nav host once the gate is Ready. */
    private var gmailLinkResult by mutableStateOf<GmailLinkResult?>(null)

    /** Drops duplicate/replayed callback intents (recreate, duplicate delivery). */
    private lateinit var gmailLinkIntentGate: GmailLinkIntentGate

    @Inject
    lateinit var sessions: SessionRepository

    @Inject
    lateinit var autoCategory: AutoCategoryScheduler

    @Inject
    lateinit var autoSync: AutoSyncScheduler

    @Inject
    lateinit var incrementalSync: IncrementalSyncUseCase

    @Inject
    lateinit var autoCategoryRun: AutoCategoryUseCase

    /** True for builds that delegate Gmail import to the Go backend (contract §9). */
    @Inject
    lateinit var gmailLink: GmailLinkRepository

    /** Credential Manager needs the running Activity for the Google account sheet. */
    @Inject
    lateinit var activityHost: ActivityHost

    /** CR-010: widget snapshot + local notification baseline refresher. */
    @Inject
    lateinit var homeSurface: HomeSurfaceCoordinator

    @Inject
    lateinit var transactions: TransactionRepository

    @Inject
    lateinit var serverFinance: ServerFinanceRepository

    /**
     * The only activity. Its base context is created from the system configuration, so the
     * Indonesian pin has to be applied here as well as in the application (see [AppLocale]).
     */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // NFR-16 keeps the recap out of the recents thumbnail and blocks screen capture.
        // Debug builds opt out (PAM_ALLOW_SCREEN_CAPTURE) so the screen can be mirrored while
        // testing; the release build type hard-codes the flag to false.
        if (!BuildConfig.PAM_ALLOW_SCREEN_CAPTURE) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        }
        activityHost.attach(this)
        homeSurface.start()
        gmailLinkIntentGate = GmailLinkIntentGate(
            savedInstanceState?.getString(GmailLinkIntentGate.KEY_HANDLED_INTENT),
        )
        readGmailLink(intent)
        readSurfaceIntent(intent)
        setContent {
            PamTheme {
                com.pam.recap.ui.feature.status.UpdateStatusActionProvider {
                    Box(modifier = Modifier.fillMaxSize().background(Ink)) {
                        PamNavHost(
                            gmailLinkResult = gmailLinkResult,
                            onGmailLinkHandled = { gmailLinkResult = null },
                        )
                    }
                }
            }
        }
    }

    /**
     * The OAuth callback returns from the browser as `pam://gmail/connected?status=…&reason=…`
     * (contract §2). Only the projection is kept; no token or code is read or stored.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readGmailLink(intent)
        readSurfaceIntent(intent)
    }

    override fun onDestroy() {
        activityHost.detach(this)
        super.onDestroy()
    }

    private fun readGmailLink(intent: Intent?) {
        val data = intent?.data
        val result = gmailLinkIntentGate.accept(
            action = intent?.action,
            data = data?.toString(),
            scheme = data?.scheme,
            host = data?.host,
            path = data?.path,
            status = data?.getQueryParameter("status"),
            reason = data?.getQueryParameter("reason"),
        ) ?: return
        gmailLinkResult = result
    }

    /**
     * CR-010 deep-link routing. The navigation graph is deliberately untouched: validated targets
     * are exposed through [PamPendingNavigation] for the Lead to collect in `PamNavHost`.
     */
    private fun readSurfaceIntent(intent: Intent?) {
        // The widget scope rides both in extras and in the intent data URI; readTap prefers the
        // extras and falls back to the URI, so a rebuilt cold-launch intent keeps its bank/month.
        val widgetTap = WidgetIntents.readTap(intent)
        val action = intent?.action ?: return
        val singleAction = action == TransactionNotificationIntents.ACTION_OPEN_TRANSACTION
        val groupAction = action == TransactionNotificationIntents.ACTION_OPEN_TRANSACTIONS
        if (widgetTap == null && !singleAction && !groupAction) return
        val transactionId = intent.getStringExtra(TransactionNotificationIntents.EXTRA_TRANSACTION_ID)
        val transactionIds = intent
            .getStringExtra(TransactionNotificationIntents.EXTRA_TRANSACTION_IDS)
            ?.split(',')
            ?.filter { it.isNotBlank() }
            .orEmpty()
        // Consume now: a configuration change or replayed launch must not re-navigate.
        intent.action = null

        lifecycleScope.launch {
            // A widget target reads no owner data, so it can be parked before the session is
            // restored. PamNavHost holds it until the gate is Ready and clears it on a definitive
            // signed-out state, which is exactly the owner-scope guard a cold launch needs.
            if (widgetTap != null) {
                PamPendingNavigation.emit(
                    PamPendingTarget.Overview(
                        bank = widgetTap.bank,
                        monthId = widgetTap.monthId,
                    ),
                )
                return@launch
            }
            val session = sessions.current()
            if (session == null) {
                PamPendingNavigation.emit(PamPendingTarget.SignIn)
                return@launch
            }
            when {
                groupAction -> PamPendingNavigation.emit(
                    PamPendingTarget.Transactions(transactionIds),
                )
                singleAction && transactionId != null -> {
                    val exists = transactionExists(session.ownerId, transactionId)
                    PamPendingNavigation.emit(
                        if (exists) {
                            PamPendingTarget.TransactionDetail(transactionId)
                        } else {
                            PamPendingTarget.Transactions(emptyList())
                        },
                    )
                }
            }
        }
    }

    private suspend fun transactionExists(ownerId: String, transactionId: String): Boolean {
        return runCatching {
            if (transactions.get(ownerId, transactionId) != null) {
                true
            } else if (serverFinance.isEnabled) {
                serverFinance.get(ownerId, transactionId) is Outcome.Success
            } else {
                false
            }
        }.getOrDefault(false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(
            GmailLinkIntentGate.KEY_HANDLED_INTENT,
            gmailLinkIntentGate.handledKeySnapshot,
        )
    }

    /**
     * Foreground freshness check: on every return to the app, if the last attempt is older than the
     * cooldown, run one delta. It shares the single-flight gate with the worker, so a background run
     * in progress makes this a no-op instead of a second import.
     */
    override fun onStart() {
        super.onStart()
        // CR-010: refresh the widget aggregate and advance the notification watermark before any
        // foreground sync. A slow/failed backend must never block the existing sync path below.
        lifecycleScope.launch { runCatching { homeSurface.onForeground() } }
        lifecycleScope.launch {
            val ownerId = sessions.current()?.ownerId ?: return@launch
            // Hosted builds delegate Gmail import to the Go backend (contract §9). The legacy
            // device pipeline must stay off there: it has no mailbox token, so it would only
            // record a partial run and surface a false "Perlu perhatian" banner. Local mode (no
            // backend configured) keeps the original foreground freshness check.
            if (gmailLink.isEnabled) {
                runCatching { autoSync.cancelAll() }
            } else {
                // Idempotent; also covers an install that was already signed in before this feature.
                runCatching { autoSync.ensureScheduled(ownerId) }
                runCatching { incrementalSync.hydrate(ownerId) }
                runCatching { incrementalSync.runIfStale() }
            }
            // The drain itself is throttled by the server; a foreground visit just makes sure the
            // schedule exists and the panel has a fresh backlog number.
            runCatching { autoCategory.ensureScheduled(ownerId) }
            // One bounded drain attempt: the server answers "not_due" without any provider call
            // when its 2-hour window is closed, and this is what fills the status panel.
            runCatching { autoCategoryRun.runIfConnected(ownerId) }
            // The foreground sync above may have committed rows after the first refresh; run one
            // more cycle so the widget count and notification watermark include them immediately.
            runCatching { homeSurface.onForeground() }
        }
    }
}
