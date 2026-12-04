package com.pam.recap.ui.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pam.recap.R
import com.pam.recap.ui.components.EyebrowText
import com.pam.recap.ui.components.GlassCard
import com.pam.recap.ui.components.GlassTopBar
import com.pam.recap.ui.components.LoadingShimmer
import com.pam.recap.ui.components.MoneyTone
import com.pam.recap.ui.components.NoticeBanner
import com.pam.recap.ui.components.PamScaffold
import com.pam.recap.ui.components.PillButton
import com.pam.recap.ui.components.PillButtonStyle
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.LabelEyebrow
import com.pam.recap.ui.theme.LabelM
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.TitleL
import com.pam.recap.ui.util.appErrorRes

/**
 * R-08: the separate Status Penghapusan surface. It is deliberately session-free — the 202 revoked
 * the tokens — and reads progress with the receipt only. PENDING maps to "Sedang diproses" and
 * COMPLETED to "Penghapusan selesai"; a failed read keeps the retry visible instead of guessing.
 */
@Composable
fun DeletionStatusScreen(
    onBackToSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DeletionStatusViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    PamScaffold(
        modifier = modifier,
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.deletion_status_title),
                onBack = onBackToSignIn,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(PamSpacing.sm),
        ) {
            NoticeBanner(
                text = stringResource(R.string.deletion_status_received),
                tone = MoneyTone.Income,
                icon = Icons.Rounded.CheckCircle,
            )

            if (state.loading) {
                LoadingShimmer(rows = 2, showHero = true)
                return@Column
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                EyebrowText(text = stringResource(R.string.deletion_status_title))
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                Text(
                    text = stringResource(
                        if (state.isCompleted) {
                            R.string.deletion_status_completed
                        } else {
                            R.string.deletion_status_pending
                        },
                    ),
                    style = TitleL,
                    color = OnInk,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xxs))
                Text(
                    text = stringResource(
                        if (state.isCompleted) {
                            R.string.deletion_status_body_completed
                        } else {
                            R.string.deletion_status_body_pending
                        },
                        state.slaDays,
                    ),
                    style = BodyM,
                    color = OnInkMuted,
                )
                Spacer(modifier = Modifier.height(PamSpacing.sm))
                Text(
                    text = stringResource(R.string.deletion_status_receipt),
                    style = LabelEyebrow,
                    color = OnInkMuted,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xxs))
                Text(
                    text = state.receipt,
                    style = LabelM,
                    color = OnInk,
                )
            }

            if (state.error != null) {
                NoticeBanner(
                    text = stringResource(
                        if (state.receipt.isBlank()) {
                            appErrorRes(requireNotNull(state.error))
                        } else {
                            R.string.deletion_status_failed
                        },
                    ),
                    tone = MoneyTone.Expense,
                )
            }

            PillButton(
                text = stringResource(R.string.deletion_status_save),
                onClick = {
                    if (state.receipt.isNotBlank()) {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("deletion-receipt", state.receipt),
                        )
                        copied = true
                    }
                },
                style = PillButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
            if (copied) {
                Text(
                    text = stringResource(R.string.deletion_status_copied),
                    style = LabelM,
                    color = OnInkMuted,
                )
            }
            PillButton(
                text = stringResource(R.string.deletion_status_check),
                onClick = {
                    copied = false
                    viewModel.refresh()
                },
                loading = state.loading,
                modifier = Modifier.fillMaxWidth(),
            )
            PillButton(
                text = stringResource(R.string.deletion_status_back_to_signin),
                onClick = onBackToSignIn,
                style = PillButtonStyle.Ghost,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
