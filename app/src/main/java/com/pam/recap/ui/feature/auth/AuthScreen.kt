package com.pam.recap.ui.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pam.recap.R
import com.pam.recap.ui.components.MoneyTone
import com.pam.recap.ui.components.NoticeBanner
import com.pam.recap.ui.components.PamScaffold
import com.pam.recap.ui.components.PillButton
import com.pam.recap.ui.components.PillButtonStyle
import com.pam.recap.ui.theme.Accent
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.DisplayL
import com.pam.recap.ui.theme.LabelL
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.OnPrimary
import com.pam.recap.ui.theme.OutlineVariant
import com.pam.recap.ui.theme.PamRadius
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.Primary
import com.pam.recap.ui.theme.Surface
import com.pam.recap.ui.theme.SurfaceLow
import com.pam.recap.ui.theme.TitleM
import com.pam.recap.ui.util.appErrorRes

/** Stable tags for the Google entry Compose tests. */
object AuthTestTags {
    const val TAB_DAFTAR = "auth_tab_daftar"
    const val TAB_MASUK = "auth_tab_masuk"
    const val GOOGLE_CONTINUE = "auth_google_continue"
}

/**
 * Stitch 06 Masuk & Daftar. The tab only changes copy; the single Google action is the entry point
 * for both a new identity (Daftar) and a returning one (Masuk). When the build has no Google
 * client ID the action is replaced by a truthful notice instead of a button that can never work.
 */
@Composable
fun AuthScreen(
    modifier: Modifier = Modifier,
    /**
     * R-08: opens the read-only deletion status for the receipt of the account that last used this
     * device. Null keeps the surface hidden (tests and previews that have no receipt).
     */
    onOpenDeletionStatus: (() -> Unit)? = null,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    PamScaffold(modifier = modifier) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = PamSpacing.xl),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(PamRadius.card))
                        .background(Primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(modifier = Modifier.height(PamSpacing.md))
                Text(
                    text = stringResource(R.string.app_name),
                    style = DisplayL,
                    color = OnInk,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                Text(
                    text = stringResource(R.string.auth_tagline),
                    style = BodyM,
                    color = OnInkMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xxl))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(PamRadius.card))
                        .background(Surface)
                        .border(
                            width = 1.dp,
                            color = OutlineVariant,
                            shape = RoundedCornerShape(PamRadius.card),
                        )
                        .padding(PamSpacing.sm),
                ) {
                    AuthTabList(
                        selected = state.tab,
                        enabled = !state.busy,
                        onSelect = viewModel::selectTab,
                    )
                    Spacer(modifier = Modifier.height(PamSpacing.sm))

                    state.error?.let { error ->
                        NoticeBanner(
                            text = stringResource(appErrorRes(error)),
                            tone = MoneyTone.Expense,
                            icon = Icons.Rounded.ErrorOutline,
                        )
                        Spacer(modifier = Modifier.height(PamSpacing.sm))
                    }

                    if (state.googleAvailable) {
                        GoogleContinueButton(
                            busy = state.busy,
                            onClick = viewModel::continueWithGoogle,
                        )
                    } else {
                        GoogleUnavailableNotice()
                    }
                }

                // R-08: the receipt survives the session a 202 revoked, so the owner can come back
                // here after a restart. The callback is only wired when the receipt's provenance
                // matches the account that last used this device.
                val openDeletionStatus = onOpenDeletionStatus
                if (state.hasSignedOutDeletionStatus && openDeletionStatus != null) {
                    Spacer(modifier = Modifier.height(PamSpacing.md))
                    Text(
                        text = stringResource(R.string.auth_deletion_status_body),
                        style = BodyM,
                        color = OnInkMuted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(PamSpacing.xs))
                    PillButton(
                        text = stringResource(R.string.auth_deletion_status_action),
                        onClick = openDeletionStatus,
                        style = PillButtonStyle.Ghost,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthTabList(
    selected: AuthTab,
    enabled: Boolean,
    onSelect: (AuthTab) -> Unit,
) {
    val tablistDescription = stringResource(R.string.auth_tablist_desc)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(PamRadius.pill))
            .background(SurfaceLow)
            .padding(4.dp)
            .selectableGroup()
            .semantics { contentDescription = tablistDescription },
    ) {
        AuthTab.entries.forEach { tab ->
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(PamRadius.pill))
                    .background(if (isSelected) Primary else Color.Transparent)
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.Tab,
                        onClick = { onSelect(tab) },
                    )
                    .testTag(
                        when (tab) {
                            AuthTab.DAFTAR -> AuthTestTags.TAB_DAFTAR
                            AuthTab.MASUK -> AuthTestTags.TAB_MASUK
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        when (tab) {
                            AuthTab.DAFTAR -> R.string.auth_tab_daftar
                            AuthTab.MASUK -> R.string.auth_tab_masuk
                        },
                    ),
                    style = LabelL,
                    color = if (isSelected) OnPrimary else OnInkMuted,
                )
            }
        }
    }
}

@Composable
private fun GoogleContinueButton(busy: Boolean, onClick: () -> Unit) {
    val loadingDescription = stringResource(R.string.status_loading)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(PamRadius.pill))
            .background(Primary)
            .clickable(
                enabled = !busy,
                role = Role.Button,
                onClick = onClick,
            )
            .testTag(AuthTestTags.GOOGLE_CONTINUE)
            .semantics { if (busy) stateDescription = loadingDescription }
            .padding(horizontal = PamSpacing.xl, vertical = PamSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Surface)
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "G", style = TitleM, color = OnInk)
            }
            Spacer(modifier = Modifier.width(PamSpacing.sm))
            Text(
                text = stringResource(R.string.auth_continue_google),
                style = LabelL,
                color = OnPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (busy) {
                Spacer(modifier = Modifier.width(PamSpacing.xs))
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = OnPrimary,
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

@Composable
private fun GoogleUnavailableNotice() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PamRadius.control))
            .background(SurfaceLow)
            .padding(PamSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(PamSpacing.sm),
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = OnInkMuted,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(R.string.auth_google_unavailable),
            style = BodyM,
            color = OnInkMuted,
        )
    }
}
