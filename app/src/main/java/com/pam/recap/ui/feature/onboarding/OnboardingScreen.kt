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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pam.recap.R
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.ui.components.PamScaffold
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.BodyS
import com.pam.recap.ui.theme.DisplayL
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.OutlineVariant
import com.pam.recap.ui.theme.PamRadius
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.Primary
import com.pam.recap.ui.theme.Surface
import com.pam.recap.ui.theme.TitleM
import com.pam.recap.ui.util.appErrorRes

/**
 * Daftar (Finance Mobile v0.3): pick at least one reviewed bank, or save one "Bank Lain" name when
 * the catalog has no match. The backend persists the choice and upgrades this session; the gate
 * then moves to the Gmail decision. No bank balance is claimed here and no Gmail access is
 * requested.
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
            if (state.loading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            } else {
                if (state.banks.isNotEmpty()) {
                    BankSearchField(query = state.query, onQueryChange = viewModel::setQuery)
                    Spacer(modifier = Modifier.height(PamSpacing.sm))
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = PamSpacing.sm),
                ) {
                    if (state.banks.isEmpty()) {
                        item {
                            Column(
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
                        }
                    } else if (state.filteredBanks.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.onboarding_search_empty),
                                style = BodyM,
                                color = OnInkMuted,
                            )
                        }
                    } else {
                        items(state.filteredBanks, key = { it.id }) { bank ->
                            BankRow(
                                bank = bank,
                                checked = bank.id in state.selected,
                                enabled = !state.submitting,
                                onToggle = { viewModel.toggle(bank.id) },
                            )
                        }
                    }
                    item {
                        OtherBankSection(
                            expanded = state.showCustomName,
                            customName = state.customName,
                            showError = state.customNameError,
                            enabled = !state.submitting,
                            onExpand = viewModel::showCustomName,
                            onHide = viewModel::hideCustomName,
                            onNameChange = viewModel::setCustomName,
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
private fun BankSearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = BodyS.copy(fontSize = 14.sp),
        placeholder = {
            Text(
                text = stringResource(R.string.onboarding_search_placeholder),
                style = BodyS,
                color = OnInkMuted,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = OnInkMuted,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_clear),
                        tint = OnInkMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else {
            null
        },
        shape = RoundedCornerShape(PamRadius.sm),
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

@Composable
private fun OtherBankSection(
    expanded: Boolean,
    customName: String,
    showError: Boolean,
    enabled: Boolean,
    onExpand: () -> Unit,
    onHide: () -> Unit,
    onNameChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = PamSpacing.md),
    ) {
        if (!expanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onExpand, enabled = enabled) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(PamSpacing.xxs))
                    Text(text = stringResource(R.string.onboarding_other_bank))
                }
            }
            Text(
                text = stringResource(R.string.onboarding_other_bank_body),
                style = BodyS,
                color = OnInkMuted,
            )
        } else {
            Text(
                text = stringResource(R.string.onboarding_other_bank),
                style = TitleM,
                color = OnInk,
            )
            Text(
                text = stringResource(R.string.onboarding_other_bank_body),
                style = BodyS,
                color = OnInkMuted,
            )
            Spacer(modifier = Modifier.height(PamSpacing.xs))
            OutlinedTextField(
                value = customName,
                onValueChange = onNameChange,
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
                supportingText = if (showError) {
                    {
                        Text(
                            text = stringResource(R.string.onboarding_custom_name_error),
                            style = BodyS,
                        )
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                ),
                shape = RoundedCornerShape(PamRadius.sm),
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
            TextButton(onClick = onHide, enabled = enabled) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    }
}
