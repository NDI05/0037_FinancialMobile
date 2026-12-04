package com.pam.recap.ui.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pam.recap.R
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.ui.components.GlassCard
import com.pam.recap.ui.components.MoneyTone
import com.pam.recap.ui.components.NoticeBanner
import com.pam.recap.ui.components.PamScaffold
import com.pam.recap.ui.components.PillButton
import com.pam.recap.ui.components.PillButtonStyle
import com.pam.recap.ui.components.SearchField
import com.pam.recap.ui.theme.Accent
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.BodyS
import com.pam.recap.ui.theme.HeadlineM
import com.pam.recap.ui.theme.IncomeMint
import com.pam.recap.ui.theme.LabelM
import com.pam.recap.ui.theme.OnAccent
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.OutlineVariant
import com.pam.recap.ui.theme.PamRadius
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.Primary
import com.pam.recap.ui.theme.Surface
import com.pam.recap.ui.theme.SurfaceLow
import com.pam.recap.ui.theme.TitleM
import com.pam.recap.ui.util.appErrorRes

/**
 * Stitch 07/08 Daftar in one host: step 1 collects the mandatory bank selection (FR-84) and step 2
 * asks for the optional Gmail import. Nothing is committed until step 2 calls
 * [OnboardingViewModel.chooseGmail]; a failure leaves the owner on the current step (FR-83).
 */
@Composable
fun OnboardingScreen(
    onCompleted: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.completed) {
        if (state.completed) onCompleted(state.completedWithConnect)
    }

    PamScaffold(modifier = modifier) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
        ) {
            when (state.step) {
                OnboardingStep.BANKS -> BanksStep(
                    state = state,
                    onQueryChange = viewModel::setQuery,
                    onToggle = viewModel::toggle,
                    onShowCustomName = viewModel::showCustomName,
                    onHideCustomName = viewModel::hideCustomName,
                    onCustomNameChange = viewModel::setCustomName,
                    onRetry = viewModel::load,
                    onContinue = viewModel::continueToGmail,
                )

                OnboardingStep.GMAIL -> GmailStep(
                    state = state,
                    onBack = viewModel::backToBanks,
                    onChooseGmail = viewModel::chooseGmail,
                )
            }
        }
    }
}

@Composable
private fun BanksStep(
    state: OnboardingUiState,
    onQueryChange: (String) -> Unit,
    onToggle: (String) -> Unit,
    onShowCustomName: () -> Unit,
    onHideCustomName: () -> Unit,
    onCustomNameChange: (String) -> Unit,
    onRetry: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        StepHeader(
            stepLabel = stringResource(R.string.onboarding_step_one),
            onBack = null,
        )
        Spacer(modifier = Modifier.height(PamSpacing.md))
        Text(
            text = stringResource(R.string.onboarding_banks_title),
            style = HeadlineM,
            color = OnInk,
        )
        Spacer(modifier = Modifier.height(PamSpacing.xxs))
        Text(
            text = stringResource(R.string.onboarding_banks_subtitle),
            style = BodyM,
            color = OnInkMuted,
        )
        Spacer(modifier = Modifier.height(PamSpacing.lg))

        SearchField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = stringResource(R.string.onboarding_search_placeholder),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(PamSpacing.sm))

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.loading && state.banks.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                state.banks.isEmpty() -> {
                    EmptyBankList(onRetry = onRetry)
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = PamSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(PamSpacing.sm),
                    ) {
                        if (state.filteredBanks.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.onboarding_search_empty),
                                    style = BodyM,
                                    color = OnInkMuted,
                                )
                            }
                        }
                        items(state.filteredBanks, key = { it.id }) { bank ->
                            BankOptionCard(
                                bank = bank,
                                selected = bank.id in state.selected,
                                enabled = !state.submitting,
                                onToggle = { onToggle(bank.id) },
                            )
                        }
                        item {
                            OtherBankCard(
                                expanded = state.showCustomName,
                                customName = state.customName,
                                showError = state.customNameError,
                                enabled = !state.submitting,
                                onExpand = onShowCustomName,
                                onHide = onHideCustomName,
                                onNameChange = onCustomNameChange,
                            )
                        }
                    }
                }
            }
        }

        state.error?.let { error ->
            Spacer(modifier = Modifier.height(PamSpacing.sm))
            NoticeBanner(
                text = stringResource(appErrorRes(error)),
                tone = MoneyTone.Expense,
                icon = Icons.Rounded.ErrorOutline,
                action = {
                    TextButton(onClick = onRetry) {
                        Text(
                            text = stringResource(R.string.action_retry),
                            style = LabelM,
                            color = OnInk,
                        )
                    }
                },
            )
        }

        Spacer(modifier = Modifier.height(PamSpacing.sm))
        PillButton(
            text = stringResource(R.string.onboarding_banks_cta),
            onClick = onContinue,
            enabled = state.canSubmit && !state.loading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GmailStep(
    state: OnboardingUiState,
    onBack: () -> Unit,
    onChooseGmail: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        StepHeader(
            stepLabel = stringResource(R.string.onboarding_step_two),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(PamSpacing.md))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(PamRadius.card))
                    .background(Accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mail,
                    contentDescription = null,
                    tint = OnAccent,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(PamSpacing.md))
            Text(
                text = stringResource(R.string.onboarding_gmail_title),
                style = HeadlineM,
                color = OnInk,
            )
            Spacer(modifier = Modifier.height(PamSpacing.xxs))
            Text(
                text = stringResource(R.string.onboarding_gmail_subtitle),
                style = BodyM,
                color = OnInkMuted,
            )
            Spacer(modifier = Modifier.height(PamSpacing.lg))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = PamRadius.card,
            ) {
                GmailBullet(text = stringResource(R.string.onboarding_gmail_bullet_qris))
                Spacer(modifier = Modifier.height(PamSpacing.sm))
                GmailBullet(text = stringResource(R.string.onboarding_gmail_bullet_income))
            }
            state.error?.let { error ->
                Spacer(modifier = Modifier.height(PamSpacing.md))
                NoticeBanner(
                    text = stringResource(appErrorRes(error)),
                    tone = MoneyTone.Expense,
                    icon = Icons.Rounded.ErrorOutline,
                )
            }
            Spacer(modifier = Modifier.height(PamSpacing.md))
        }

        Spacer(modifier = Modifier.height(PamSpacing.sm))
        PillButton(
            text = stringResource(R.string.onboarding_gmail_connect),
            onClick = { onChooseGmail(true) },
            enabled = !state.submitting,
            loading = state.submitting,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(PamSpacing.sm))
        PillButton(
            text = stringResource(R.string.onboarding_gmail_skip),
            onClick = { onChooseGmail(false) },
            style = PillButtonStyle.Secondary,
            enabled = !state.submitting,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StepHeader(stepLabel: String, onBack: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = OnInk,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
        Spacer(modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(PamRadius.pill))
                .background(SurfaceLow)
                .padding(horizontal = PamSpacing.sm, vertical = PamSpacing.xxs),
        ) {
            Text(
                text = stepLabel,
                style = LabelM,
                color = OnInkMuted,
            )
        }
    }
}

@Composable
private fun EmptyBankList(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = PamSpacing.md),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_empty),
            style = BodyM,
            color = OnInkMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(PamSpacing.sm))
        TextButton(onClick = onRetry) {
            Text(text = stringResource(R.string.onboarding_retry))
        }
    }
}

@Composable
private fun BankOptionCard(
    bank: BankOption,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val shape = RoundedCornerShape(PamRadius.card)
    val importSupported = bank.importSupport.qris ||
        bank.importSupport.transfer ||
        bank.importSupport.biFast
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(shape)
            .background(Surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Primary else OutlineVariant,
                shape = shape,
            )
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onToggle,
            )
            .padding(PamSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BankMonogram(
            label = bank.displayName.take(1).uppercase(),
            highlighted = selected,
        )
        Spacer(modifier = Modifier.width(PamSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = bank.displayName,
                style = TitleM,
                color = OnInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    if (importSupported) {
                        R.string.onboarding_bank_mode_email_manual
                    } else {
                        R.string.onboarding_bank_mode_manual
                    },
                ),
                style = LabelM,
                color = OnInkMuted,
            )
        }
        Icon(
            imageVector = if (selected) {
                Icons.Rounded.CheckCircle
            } else {
                Icons.Rounded.RadioButtonUnchecked
            },
            contentDescription = null,
            tint = if (selected) Primary else OutlineVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun OtherBankCard(
    expanded: Boolean,
    customName: String,
    showError: Boolean,
    enabled: Boolean,
    onExpand: () -> Unit,
    onHide: () -> Unit,
    onNameChange: (String) -> Unit,
) {
    val shape = RoundedCornerShape(PamRadius.card)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Surface)
            .border(
                width = if (expanded) 2.dp else 1.dp,
                color = if (expanded) Primary else OutlineVariant,
                shape = shape,
            )
            .padding(PamSpacing.md),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = expanded,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onClick = { if (expanded) onHide() else onExpand() },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BankMonogram(label = "L", highlighted = expanded)
            Spacer(modifier = Modifier.width(PamSpacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.onboarding_other_bank),
                    style = TitleM,
                    color = OnInk,
                )
                Text(
                    text = stringResource(R.string.onboarding_bank_mode_manual),
                    style = LabelM,
                    color = OnInkMuted,
                )
            }
            Icon(
                imageVector = if (expanded) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = if (expanded) Primary else OutlineVariant,
                modifier = Modifier.size(24.dp),
            )
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(PamSpacing.sm))
            OutlinedTextField(
                value = customName,
                onValueChange = { value ->
                    onNameChange(value.take(OnboardingUiState.MAX_CUSTOM_BANK_NAME))
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                singleLine = true,
                isError = showError,
                label = { Text(text = stringResource(R.string.onboarding_custom_name_label)) },
                placeholder = {
                    Text(
                        text = stringResource(R.string.onboarding_custom_name_placeholder),
                        style = BodyS,
                        color = OnInkMuted,
                    )
                },
                supportingText = {
                    Text(
                        text = if (showError) {
                            stringResource(R.string.onboarding_custom_name_error)
                        } else {
                            stringResource(
                                R.string.onboarding_custom_name_counter,
                                customName.length,
                            )
                        },
                        style = BodyS,
                    )
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                ),
                shape = RoundedCornerShape(PamRadius.control),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = OutlineVariant,
                    focusedTextColor = OnInk,
                    unfocusedTextColor = OnInk,
                    cursorColor = Primary,
                ),
            )
        }
    }
}

@Composable
private fun BankMonogram(label: String, highlighted: Boolean) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(PamRadius.control))
            .background(if (highlighted) Accent else SurfaceLow)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TitleM,
            color = OnInk,
        )
    }
}

@Composable
private fun GmailBullet(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PamSpacing.sm),
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = IncomeMint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            style = BodyM,
            color = OnInk,
        )
    }
}
