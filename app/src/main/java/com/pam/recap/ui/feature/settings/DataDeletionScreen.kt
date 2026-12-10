package com.pam.recap.ui.feature.settings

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pam.recap.R
import com.pam.recap.ui.components.EyebrowText
import com.pam.recap.ui.components.GlassCard
import com.pam.recap.ui.components.GlassTopBar
import com.pam.recap.ui.components.MoneyTone
import com.pam.recap.ui.components.NoticeBanner
import com.pam.recap.ui.components.PamScaffold
import com.pam.recap.ui.components.PillButton
import com.pam.recap.ui.components.PillButtonStyle
import com.pam.recap.ui.components.StatusChip
import com.pam.recap.ui.components.StatusChipKind
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.DisplayM
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.LabelM
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.PamSpacing

/**
 * §8 Data deletion: retention explanation before anything happens (FR-48), a re-authentication
 * affordance (FR-47), an explicit confirmation, and a recorded outcome.
 */
@Composable
fun DataDeletionScreen(
    onBack: () -> Unit,
    /** R-08: a server receipt opens the public Status Penghapusan screen; null is device-only. */
    onDeleted: (String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DataDeletionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // A 202 revokes the session, so the receipt — not the old screen — is the next surface.
    LaunchedEffect(state.receipt) {
        state.receipt?.let(onDeleted)
    }

    PamScaffold(
        modifier = modifier,
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.deletion_title),
                onBack = onBack,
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
            EyebrowText(text = stringResource(R.string.deletion_eyebrow))
            Text(
                text = stringResource(R.string.deletion_headline),
                style = DisplayM,
                color = OnInk,
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.deletion_retention),
                    style = BodyM,
                    color = OnInkMuted,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                Text(
                    text = stringResource(R.string.deletion_what_removed),
                    style = BodyM,
                    color = OnInkMuted,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xxs))
                Text(
                    text = stringResource(R.string.deletion_what_stays),
                    style = BodyM,
                    color = OnInkMuted,
                )
            }

            when (state.step) {
                DeletionStep.Explanation -> {
                    PillButton(
                        text = stringResource(R.string.action_continue),
                        onClick = viewModel::continueToConfirm,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PillButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = { viewModel.clearSensitive(); onBack() },
                        style = PillButtonStyle.Ghost,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                DeletionStep.Confirm -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        EyebrowText(text = stringResource(R.string.deletion_permanent_title))
                        Spacer(modifier = Modifier.height(PamSpacing.xxs))
                        Text(
                            text = stringResource(R.string.deletion_permanent_body),
                            style = BodyM,
                            color = OnInkMuted,
                        )
                    }
                    Text(
                        text = stringResource(R.string.deletion_type_prompt),
                        style = BodyM,
                        color = OnInkMuted,
                    )
                    OutlinedTextField(
                        value = state.confirmationInput,
                        onValueChange = viewModel::onConfirmationChange,
                        label = { Text(stringResource(R.string.deletion_type_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (state.reauthWithGoogle) {
                        Text(
                            text = stringResource(R.string.deletion_google_reauth),
                            style = BodyM,
                            color = OnInkMuted,
                        )
                    } else {
                        OutlinedTextField(
                            value = state.serverPassword,
                            onValueChange = viewModel::onServerPasswordChange,
                            label = { Text(stringResource(R.string.deletion_password_label)) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    PillButton(
                        text = stringResource(
                            if (state.reauthWithGoogle) {
                                R.string.deletion_confirm_google
                            } else {
                                R.string.deletion_confirm
                            },
                        ),
                        onClick = viewModel::confirmDeletion,
                        enabled = state.confirmationMatches &&
                            (state.reauthWithGoogle || state.serverPassword.isNotBlank()),
                        loading = state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PillButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = { viewModel.clearSensitive(); onBack() },
                        style = PillButtonStyle.Ghost,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                DeletionStep.Done -> {
                    NoticeBanner(
                        text = stringResource(
                            if (state.deviceOnly) {
                                R.string.deletion_done
                            } else {
                                R.string.deletion_requested
                            },
                        ),
                        tone = MoneyTone.Income,
                        icon = Icons.Rounded.CheckCircle,
                    )
                    val slaDays = state.serverSlaDays
                    if (slaDays != null) {
                        // FR-48: the SLA is the backend's acknowledgement, not a promise we make.
                        Text(
                            text = stringResource(R.string.deletion_server_sla, slaDays),
                            style = LabelM,
                            color = OnInkMuted,
                        )
                    }
                    PillButton(
                        text = stringResource(
                            if (state.receipt != null) R.string.deletion_open_status else R.string.action_close,
                        ),
                        onClick = { onDeleted(state.receipt) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (state.error != null) {
                NoticeBanner(
                    text = stringResource(requireNotNull(state.error)),
                    tone = MoneyTone.Expense,
                )
            }
        }
    }
}
