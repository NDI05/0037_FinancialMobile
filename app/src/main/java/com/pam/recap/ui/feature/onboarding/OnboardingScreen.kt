package com.pam.recap.ui.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pam.recap.R
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.ui.components.PamScaffold
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.DisplayL
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.TitleM
import com.pam.recap.ui.util.appErrorRes

/**
 * Daftar (Finance Mobile v0.3): pick at least one reviewed bank. The backend persists the choice
 * and upgrades this session; the gate then moves to the Gmail decision. No bank balance is claimed
 * here and no Gmail access is requested.
 */
@Composable
fun OnboardingScreen(
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PamScaffold(modifier = modifier) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Text(
                text = stringResource(R.string.onboarding_title),
                style = DisplayL,
                color = OnInk,
            )
            Spacer(modifier = Modifier.height(PamSpacing.sm))
            Text(
                text = stringResource(R.string.onboarding_body),
                style = BodyM,
                color = OnInkMuted,
            )
            Spacer(modifier = Modifier.height(PamSpacing.lg))
            when {
                state.loading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                state.banks.isEmpty() -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_empty),
                        style = BodyM,
                        color = OnInkMuted,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = viewModel::load) {
                        Text(text = stringResource(R.string.onboarding_retry))
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = PamSpacing.xs),
                ) {
                    items(state.banks, key = { it.id }) { bank ->
                        BankRow(
                            bank = bank,
                            checked = bank.id in state.selected,
                            enabled = !state.submitting,
                            onToggle = { viewModel.toggle(bank.id) },
                        )
                    }
                }
            }
            state.error?.let { error ->
                Spacer(modifier = Modifier.height(PamSpacing.sm))
                Text(
                    text = stringResource(appErrorRes(error)),
                    style = BodyM,
                    color = OnInkMuted,
                )
            }
            Spacer(modifier = Modifier.height(PamSpacing.md))
            Button(
                onClick = viewModel::submit,
                enabled = state.canSubmit,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.onboarding_continue))
            }
        }
    }
}

@Composable
private fun BankRow(
    bank: BankOption,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PamSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = bank.displayName, style = TitleM, color = OnInk)
            if (bank.importSupport.qris || bank.importSupport.transfer || bank.importSupport.biFast) {
                Text(
                    text = stringResource(R.string.onboarding_bank_import_supported),
                    style = BodyM,
                    color = OnInkMuted,
                )
            }
        }
        Checkbox(checked = checked, onCheckedChange = { onToggle() }, enabled = enabled)
    }
}
