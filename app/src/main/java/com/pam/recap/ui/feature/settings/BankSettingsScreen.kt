package com.pam.recap.ui.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import com.pam.recap.ui.components.NoticeBanner
import com.pam.recap.ui.components.PamScaffold
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.BodyS
import com.pam.recap.ui.theme.LabelEyebrow
import com.pam.recap.ui.theme.LabelM
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.OutlineVariant
import com.pam.recap.ui.theme.PamRadius
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.Primary
import com.pam.recap.ui.theme.Surface
import com.pam.recap.ui.theme.SurfaceLow
import com.pam.recap.ui.theme.TitleL
import com.pam.recap.ui.theme.TitleM
import com.pam.recap.ui.util.appErrorRes

/**
 * Pengaturan → Bank (FR-85). Active and archived owner banks are listed from
 * `GET /v1/me/banks?includeArchived=true`; the catalog add panel uses `GET /v1/banks/catalog`, and
 * every write is one `POST/PATCH /v1/me/banks` call. A bank already owned is never offered twice:
 * an archived row is restored instead. Each change invalidates Beranda/Transaksi/Analisis through
 * [com.pam.recap.domain.repository.BankChangeBus].
 */
@Composable
fun BankSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BankSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PamScaffold(
        modifier = modifier,
        topBar = {
            BankSettingsHeader(
                title = stringResource(R.string.bank_settings_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = PamSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(PamSpacing.sm),
        ) {
            if (!state.serverEnabled) {
                item {
                    NoticeBanner(text = stringResource(R.string.bank_settings_offline))
                }
            }
            state.error?.let { error ->
                item {
                    NoticeBanner(text = stringResource(appErrorRes(error)))
                }
            }
            item {
                Text(
                    text = stringResource(R.string.bank_settings_body),
                    style = BodyM,
                    color = OnInkMuted,
                )
            }
            item {
                AddBankToggle(
                    open = state.addOpen,
                    enabled = state.serverEnabled && !state.busy,
                    onClick = viewModel::toggleAdd,
                )
            }
            if (state.addOpen) {
                item {
                    CatalogSearchField(
                        query = state.catalogQuery,
                        onQueryChange = viewModel::setCatalogQuery,
                    )
                }
                if (state.catalogMatches.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.bank_settings_catalog_empty),
                            style = BodyM,
                            color = OnInkMuted,
                        )
                    }
                } else {
                    items(state.catalogMatches, key = { "catalog_${it.id}" }) { bank ->
                        CatalogBankRow(
                            bank = bank,
                            enabled = !state.busy,
                            onAdd = { viewModel.addCatalog(bank) },
                        )
                    }
                }
                item { SectionDivider() }
                item {
                    CustomBankField(
                        value = state.customName,
                        showError = state.customNameError,
                        canAdd = state.canAddCustom,
                        onChange = viewModel::setCustomName,
                        onAdd = viewModel::addCustom,
                    )
                }
            }

            item { BankSectionHeader(text = stringResource(R.string.bank_settings_active_section)) }
            if (state.active.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.bank_settings_empty),
                        style = BodyM,
                        color = OnInkMuted,
                    )
                }
            } else {
                items(state.active, key = { "active_${it.id}" }) { bank ->
                    ActiveBankRow(
                        bank = bank,
                        enabled = !state.busy,
                        onRename = { viewModel.startRename(bank) },
                        onArchive = { viewModel.requestArchive(bank) },
                    )
                }
            }

            if (state.archived.isNotEmpty()) {
                item { BankSectionHeader(text = stringResource(R.string.bank_settings_archived_section)) }
                items(state.archived, key = { "archived_${it.id}" }) { bank ->
                    ArchivedBankRow(
                        bank = bank,
                        enabled = !state.busy,
                        onRestore = { viewModel.restore(bank) },
                    )
                }
            }
        }
    }

    state.archiveTarget?.let { target ->
        ArchiveBankDialog(
            bank = target,
            busy = state.busy,
            onConfirm = viewModel::confirmArchive,
            onDismiss = viewModel::cancelArchive,
        )
    }
    state.renameTarget?.let { target ->
        RenameBankDialog(
            bank = target,
            value = state.renameValue,
            invalid = state.renameInvalid,
            busy = state.busy,
            onChange = viewModel::setRenameValue,
            onConfirm = viewModel::confirmRename,
            onDismiss = viewModel::cancelRename,
        )
    }
}

@Composable
private fun BankSettingsHeader(title: String, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = PamSpacing.md),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = OnInk,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = title,
            style = TitleL,
            color = OnInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun AddBankToggle(open: Boolean, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = if (open) Icons.Rounded.Close else Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(PamSpacing.xxs))
        Text(text = stringResource(R.string.bank_settings_add))
    }
}

@Composable
private fun CatalogSearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = BodyS.copy(fontSize = 14.sp),
        placeholder = {
            Text(
                text = stringResource(R.string.bank_settings_search_placeholder),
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
private fun CatalogBankRow(bank: BankOption, enabled: Boolean, onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface, RoundedCornerShape(PamRadius.lg))
            .padding(start = PamSpacing.md, end = PamSpacing.xs, top = PamSpacing.xxs, bottom = PamSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = bank.displayName,
            style = TitleM,
            color = OnInk,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAdd, enabled = enabled) {
            Text(text = stringResource(R.string.bank_settings_add))
        }
    }
}

@Composable
private fun CustomBankField(
    value: String,
    showError: Boolean,
    canAdd: Boolean,
    onChange: (String) -> Unit,
    onAdd: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PamSpacing.xs)) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = showError,
            label = { Text(text = stringResource(R.string.bank_settings_custom_label)) },
            placeholder = {
                Text(
                    text = stringResource(R.string.bank_settings_custom_hint),
                    style = BodyS,
                    color = OnInkMuted,
                )
            },
            supportingText = if (showError) {
                {
                    Text(
                        text = stringResource(R.string.bank_settings_custom_error),
                        style = BodyS,
                    )
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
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
        TextButton(onClick = onAdd, enabled = canAdd) {
            Text(text = stringResource(R.string.bank_settings_add_custom))
        }
    }
}

@Composable
private fun ActiveBankRow(
    bank: BankOption,
    enabled: Boolean,
    onRename: () -> Unit,
    onArchive: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface, RoundedCornerShape(PamRadius.lg))
            .padding(PamSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = bank.displayName,
                style = TitleM,
                color = OnInk,
                modifier = Modifier.weight(1f),
            )
            if (bank.isCustom) {
                BankBadge(text = stringResource(R.string.bank_settings_custom_badge))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            if (bank.isCustom) {
                TextButton(onClick = onRename, enabled = enabled) {
                    Text(text = stringResource(R.string.bank_settings_rename))
                }
            }
            TextButton(onClick = onArchive, enabled = enabled) {
                Text(text = stringResource(R.string.bank_settings_archive_confirm))
            }
        }
    }
}

@Composable
private fun ArchivedBankRow(bank: BankOption, enabled: Boolean, onRestore: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceLow, RoundedCornerShape(PamRadius.lg))
            .padding(start = PamSpacing.md, end = PamSpacing.xs, top = PamSpacing.xs, bottom = PamSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = bank.displayName, style = TitleM, color = OnInkMuted)
            Text(
                text = stringResource(R.string.bank_settings_archived_badge),
                style = LabelEyebrow,
                color = OnInkMuted,
            )
        }
        TextButton(onClick = onRestore, enabled = enabled) {
            Text(text = stringResource(R.string.bank_settings_restore))
        }
    }
}

@Composable
private fun BankBadge(text: String) {
    Text(
        text = text,
        style = LabelEyebrow,
        color = OnInkMuted,
        modifier = Modifier
            .background(SurfaceLow, RoundedCornerShape(PamRadius.pill))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun BankSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = LabelM,
        color = OnInkMuted,
        modifier = Modifier.padding(top = PamSpacing.sm, start = PamSpacing.xxs),
    )
}

@Composable
private fun SectionDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PamSpacing.xs)
            .height(1.dp)
            .background(OutlineVariant),
    )
}

@Composable
private fun ArchiveBankDialog(
    bank: BankOption,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.bank_settings_archive_title)) },
        text = { Text(stringResource(R.string.bank_settings_archive_body, bank.displayName)) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !busy) {
                Text(stringResource(R.string.bank_settings_archive_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        containerColor = Surface,
        shape = RoundedCornerShape(PamRadius.xl),
    )
}

@Composable
private fun RenameBankDialog(
    bank: BankOption,
    value: String,
    invalid: Boolean,
    busy: Boolean,
    onChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.bank_settings_rename_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(PamSpacing.xs)) {
                Text(text = bank.displayName, style = BodyM, color = OnInkMuted)
                OutlinedTextField(
                    value = value,
                    onValueChange = onChange,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    singleLine = true,
                    isError = invalid,
                    supportingText = if (invalid) {
                        {
                            Text(
                                text = stringResource(R.string.bank_settings_custom_error),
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
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !busy && !invalid) {
                Text(stringResource(R.string.bank_settings_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        containerColor = Surface,
        shape = RoundedCornerShape(PamRadius.xl),
    )
}
