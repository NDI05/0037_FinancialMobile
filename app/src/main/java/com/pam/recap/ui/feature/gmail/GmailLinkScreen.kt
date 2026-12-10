package com.pam.recap.ui.feature.gmail

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pam.recap.R
import com.pam.recap.domain.model.GmailLinkResult
import com.pam.recap.domain.model.GmailLinkStatus
import com.pam.recap.domain.model.GmailSyncState
import com.pam.recap.ui.components.GlassCard
import com.pam.recap.ui.components.GlassTopBar
import com.pam.recap.ui.components.KeyValueRow
import com.pam.recap.ui.components.MoneyTone
import com.pam.recap.ui.components.NoticeBanner
import com.pam.recap.ui.components.PamScaffold
import com.pam.recap.ui.components.PillButton
import com.pam.recap.ui.components.PillButtonStyle
import com.pam.recap.ui.components.StatusChip
import com.pam.recap.ui.components.StatusChipKind
import com.pam.recap.ui.theme.Accent
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.DangerRed
import com.pam.recap.ui.theme.LabelM
import com.pam.recap.ui.theme.OnAccent
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkFaint
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.OutlineVariant
import com.pam.recap.ui.theme.PamRadius
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.TitleL
import com.pam.recap.ui.theme.TitleM
import com.pam.recap.ui.util.PamDateFormat
import com.pam.recap.ui.util.appErrorRes

/** Test tags kept stable for the Compose regression tests. */
object GmailLinkTestTags {
    const val CONNECT = "gmail_link_connect"
    const val DISCONNECT = "gmail_link_disconnect"
    const val RETRY = "gmail_link_retry"
}

/**
 * "Tautkan Gmail" (contract §1–§4): the app only starts the OAuth flow on the server and opens the
 * returned URL in the browser/Custom Tab. No Google password, token or full address is handled here.
 *
 * Deep link `pam://gmail/connected?status=...&reason=...` arrives as [statusArg]/[reasonArg] from
 * the navigation route; this wrapper shows the outcome and refreshes the status. Resume also polls.
 */
@Composable
fun GmailLinkScreen(
    onBack: () -> Unit,
    statusArg: String? = null,
    reasonArg: String? = null,
    /** The onboarding step already collected the Hubungkan Gmail tap; start OAuth once. */
    autoStart: Boolean = false,
    modifier: Modifier = Modifier,
    viewModel: GmailLinkViewModel = hiltViewModel(),
    /** Overridable in tests; production opens the URL in the browser/Custom Tab. */
    urlOpener: ((String) -> Boolean)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var autoStarted by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(statusArg, reasonArg) {
        if (statusArg != null) {
            viewModel.onDeepLink(GmailLinkResult.fromWire(statusArg, reasonArg))
        }
    }

    // FR-74: choosing Hubungkan Gmail on the Daftar step is the intent; do not ask twice.
    LaunchedEffect(autoStart, state.loading, state.status, state.error, state.busy) {
        if (!autoStart || autoStarted || state.loading || state.busy) return@LaunchedEffect
        if (state.status?.connected == false && state.error == null) {
            autoStarted = true
            viewModel.connect()
        }
    }

    // Poll when the user comes back from the browser (contract §6). Cheap and owner-scoped.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(state.authorizationUrl) {
        val url = state.authorizationUrl ?: return@LaunchedEffect
        val opened = urlOpener?.invoke(url) ?: runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.isSuccess
        if (opened) viewModel.consumeAuthorizationUrl() else viewModel.onOpenUrlFailed()
    }

    GmailLinkContent(
        state = state,
        onBack = onBack,
        onConnect = viewModel::connect,
        onRequestDisconnect = viewModel::requestDisconnect,
        onConfirmDisconnect = viewModel::confirmDisconnect,
        onDismissDisconnect = viewModel::dismissDisconnect,
        onRetry = viewModel::refresh,
        onDismissResult = viewModel::dismissLinkResult,
        modifier = modifier,
    )
}

/** Stateless body: every state and action is a parameter so Robolectric can drive it directly. */
@Composable
fun GmailLinkContent(
    state: GmailLinkUiState,
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onRequestDisconnect: () -> Unit,
    onConfirmDisconnect: () -> Unit,
    onDismissDisconnect: () -> Unit,
    onRetry: () -> Unit,
    onDismissResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PamScaffold(
        modifier = modifier,
        showAurora = false,
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.gmail_link_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PamSpacing.gutter),
            verticalArrangement = Arrangement.spacedBy(PamSpacing.sm),
        ) {
            Spacer(modifier = Modifier.height(PamSpacing.lg))

            // Large lime mail icon box — Stitch identity block
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(PamRadius.lg))
                    .background(Accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mail,
                    contentDescription = null,
                    tint = OnAccent,
                    modifier = Modifier.size(32.dp),
                )
            }

            Text(
                text = stringResource(R.string.gmail_link_headline),
                style = TitleL,
                color = OnInk,
            )

            // Feature list
            GmailFeatureRow(
                icon = Icons.Rounded.Visibility,
                text = stringResource(R.string.gmail_link_feature_readonly),
            )
            GmailFeatureRow(
                icon = Icons.Rounded.Tune,
                text = stringResource(R.string.gmail_link_feature_ai_separate),
            )

            // Link result banners
            state.linkResult?.let { result ->
                NoticeBanner(
                    text = if (result.success) {
                        stringResource(R.string.gmail_link_success)
                    } else {
                        result.reason?.let { stringResource(R.string.gmail_link_failed, it) }
                            ?: stringResource(R.string.gmail_link_failed_generic)
                    },
                    tone = if (result.success) MoneyTone.Income else MoneyTone.Expense,
                    action = {
                        TextButton(onClick = onDismissResult) {
                            Text(stringResource(R.string.action_close))
                        }
                    },
                )
            }

            if (state.error != null && !state.backendGmailDisabled) {
                NoticeBanner(text = stringResource(appErrorRes(state.error)))
            }

            // Status card
            if (state.status != null || state.loading) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    if (state.loading) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(PamSpacing.lg),
                                color = OnInk,
                            )
                            Spacer(modifier = Modifier.height(PamSpacing.xs))
                            Text(
                                text = stringResource(R.string.gmail_link_connecting),
                                style = BodyM,
                                color = OnInkMuted,
                            )
                        }
                    } else {
                        GmailStatusBody(status = state.status)
                    }
                }
            }

            // Consent notice card (always shown)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.gmail_link_consent_title),
                    style = TitleM,
                    color = OnInk,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                Text(
                    text = stringResource(R.string.gmail_link_consent_notice),
                    style = BodyM,
                    color = OnInkMuted,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                Text(
                    text = stringResource(R.string.gmail_link_consent_separate),
                    style = BodyM,
                    color = OnInkMuted,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                Text(
                    text = stringResource(R.string.gmail_link_retention),
                    style = BodyM,
                    color = OnInkMuted,
                )
            }

            Spacer(modifier = Modifier.height(PamSpacing.md))

            // CTAs — primary lime "Tautkan Gmail", secondary "Lewati" or "Putuskan"
            if (state.backendGmailDisabled) {
                Text(
                    text = stringResource(R.string.gmail_link_backend_disabled),
                    style = BodyM,
                    color = OnInkMuted,
                )
            } else if (!state.enabled) {
                Text(
                    text = stringResource(R.string.gmail_link_server_required),
                    style = BodyM,
                    color = OnInkMuted,
                )
            } else {
                PillButton(
                    text = stringResource(
                        if (state.status?.connected == true) {
                            if (state.status?.needsReauth == true) {
                                R.string.gmail_link_reauth
                            } else {
                                R.string.gmail_link_reconnect
                            }
                        } else {
                            R.string.gmail_link_connect
                        },
                    ),
                    onClick = onConnect,
                    style = PillButtonStyle.Primary,
                    enabled = !state.busy && state.signedIn,
                    loading = state.busy,
                    leadingIcon = Icons.Rounded.Link,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(GmailLinkTestTags.CONNECT),
                )
                if (state.status?.connected == true) {
                    Spacer(modifier = Modifier.height(PamSpacing.xs))
                    PillButton(
                        text = stringResource(R.string.gmail_link_disconnect),
                        onClick = onRequestDisconnect,
                        style = PillButtonStyle.Secondary,
                        enabled = !state.busy,
                        leadingIcon = Icons.Rounded.LinkOff,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(GmailLinkTestTags.DISCONNECT),
                    )
                }
            }

            if (state.error != null) {
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                PillButton(
                    text = stringResource(R.string.action_retry),
                    onClick = onRetry,
                    style = PillButtonStyle.Secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(GmailLinkTestTags.RETRY),
                )
            }

            Spacer(modifier = Modifier.height(PamSpacing.xl))
        }
    }

    if (state.disconnectRequested) {
        AlertDialog(
            onDismissRequest = { if (!state.busy) onDismissDisconnect() },
            title = { Text(stringResource(R.string.gmail_link_disconnect_title)) },
            text = { Text(stringResource(R.string.gmail_link_disconnect_body)) },
            confirmButton = {
                TextButton(onClick = onConfirmDisconnect, enabled = !state.busy) {
                    Text(stringResource(R.string.gmail_link_disconnect))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDisconnect, enabled = !state.busy) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun GmailFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PamSpacing.sm),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OnInkFaint,
            modifier = Modifier.size(18.dp),
        )
        Text(text = text, style = LabelM, color = OnInkMuted)
    }
}

@Composable
private fun GmailStatusBody(status: GmailLinkStatus?) {
    val connected = status?.connected == true
    val needsReauth = connected && status?.needsReauth == true
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = if (connected) {
                status?.accountEmailMasked?.let { stringResource(R.string.gmail_link_connected_as, it) }
                    ?: stringResource(R.string.gmail_link_connected_generic)
            } else {
                stringResource(R.string.gmail_link_not_connected)
            },
            style = TitleM,
            color = OnInk,
            modifier = Modifier
                .weight(1f)
                .semantics {
                    contentDescription = when {
                        needsReauth -> "Gmail perlu ditautkan ulang"
                        connected -> "Gmail tertaut"
                        else -> "Gmail belum tertaut"
                    }
                },
        )
        StatusChip(
            kind = when {
                needsReauth -> StatusChipKind.Failed
                connected -> StatusChipKind.Connected
                else -> StatusChipKind.Empty
            },
        )
    }

    if (!connected) return

    Spacer(modifier = Modifier.height(PamSpacing.xs))
    Text(
        text = if (needsReauth) {
            stringResource(R.string.gmail_link_reauth_needed)
        } else {
            stringResource(
                when (status?.syncState) {
                    GmailSyncState.IDLE -> R.string.gmail_link_sync_idle
                    GmailSyncState.BACKFILL -> R.string.gmail_link_sync_backfill
                    GmailSyncState.DELTA -> R.string.gmail_link_sync_delta
                    GmailSyncState.ERROR -> R.string.gmail_link_sync_error
                    GmailSyncState.UNKNOWN, null -> R.string.gmail_link_sync_unknown
                },
            )
        },
        style = BodyM,
        color = if (needsReauth) DangerRed else OnInkMuted,
    )
    Spacer(modifier = Modifier.height(PamSpacing.xs))
    KeyValueRow(
        label = stringResource(R.string.gmail_link_last_sync),
        value = status?.lastSyncAt?.let { PamDateFormat.dateTime(it) }
            ?: stringResource(R.string.gmail_link_never),
    )
    KeyValueRow(
        label = stringResource(R.string.gmail_link_watch_until),
        value = status?.watchExpiresAt?.let { PamDateFormat.dateTime(it) }
            ?: stringResource(R.string.gmail_link_never),
    )
}
