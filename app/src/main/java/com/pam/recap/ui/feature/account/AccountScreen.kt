package com.pam.recap.ui.feature.account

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
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.HeadlineL
import com.pam.recap.ui.theme.LabelM
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.TitleL
import com.pam.recap.ui.util.appErrorRes

/** Stable test tags for the signed-in account editor Compose tests. */
object AccountTestTags {
    const val GOOGLE_LINK = "account_google_link"
    const val GOOGLE_LINKED = "account_google_linked"
    const val GMAIL_MANAGE = "account_gmail_manage"
}

/**
 * Signed-in "Akun" editor reached from Pengaturan (FR-51/FR-53/FR-72).
 *
 * The pre-session email/password form was retired with the v0.8 Google-only product rule. This
 * surface therefore has exactly one job: show the linked identity, let the owner attach Google,
 * and open the Gmail editor. If the session disappears, the gate replaces the screen with
 * Daftar/Masuk; the neutral notice below only covers the single frame before that redirect.
 */
@Composable
fun AccountScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGmailLink: () -> Unit = {},
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    PamScaffold(
        modifier = modifier,
        showAurora = false,
        topBar = { GlassTopBar(title = stringResource(R.string.account_title), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            EyebrowText(text = stringResource(R.string.account_eyebrow))
            Spacer(modifier = Modifier.height(PamSpacing.xs))
            Text(
                text = stringResource(R.string.account_signed_in_headline),
                style = HeadlineL,
                color = OnInk,
            )
            Spacer(modifier = Modifier.height(PamSpacing.xs))
            Text(
                text = stringResource(R.string.account_signed_in_body),
                style = BodyM,
                color = OnInkMuted,
            )

            if (!state.isSignedIn) {
                Spacer(modifier = Modifier.height(PamSpacing.md))
                NoticeBanner(
                    text = stringResource(R.string.account_session_expired),
                    tone = MoneyTone.Expense,
                )
                return@Column
            }

            SignedInSections(
                state = state,
                onLinkGoogle = viewModel::linkGoogle,
                onOpenGmailLink = onOpenGmailLink,
                onClearLinkNotices = {
                    viewModel.clearGoogleLinkError()
                    viewModel.clearGoogleLinkNotice()
                },
            )
        }
    }
}

/** Signed-in "Akun" editor: identity, Google link state and the Gmail entry point. */
@Composable
private fun SignedInSections(
    state: AccountUiState,
    onLinkGoogle: () -> Unit,
    onOpenGmailLink: () -> Unit,
    onClearLinkNotices: () -> Unit,
) {
    Spacer(modifier = Modifier.height(PamSpacing.md))
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(PamSpacing.xxs)) {
            Text(
                text = state.signedInLabel ?: stringResource(R.string.account_signed_in_profile),
                style = TitleL,
                color = OnInk,
            )
            Text(
                text = stringResource(R.string.account_backend_badge),
                style = LabelM,
                color = OnInkMuted,
            )
        }
    }

    if (state.googleLinked) {
        Spacer(modifier = Modifier.height(PamSpacing.sm))
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(AccountTestTags.GOOGLE_LINKED),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(PamSpacing.xxs)) {
                Text(
                    text = stringResource(R.string.account_google_linked_title),
                    style = TitleL,
                    color = OnInk,
                )
                Text(
                    text = stringResource(R.string.account_google_linked_body),
                    style = BodyM,
                    color = OnInkMuted,
                )
            }
        }
    } else if (state.showGoogleLinkCard) {
        Spacer(modifier = Modifier.height(PamSpacing.sm))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(PamSpacing.xs)) {
                Text(
                    text = stringResource(R.string.account_google_link_title),
                    style = TitleL,
                    color = OnInk,
                )
                Text(
                    text = stringResource(R.string.account_google_link_body),
                    style = BodyM,
                    color = OnInkMuted,
                )
                PillButton(
                    text = stringResource(R.string.account_google_link_action),
                    onClick = onLinkGoogle,
                    loading = state.googleBusy,
                    enabled = !state.googleBusy,
                    leadingIcon = Icons.Rounded.Link,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(AccountTestTags.GOOGLE_LINK),
                )
            }
        }
    }

    if (state.googleLinkError != null) {
        Spacer(modifier = Modifier.height(PamSpacing.sm))
        NoticeBanner(
            text = stringResource(appErrorRes(requireNotNull(state.googleLinkError))),
            tone = MoneyTone.Neutral,
        )
        Spacer(modifier = Modifier.height(PamSpacing.xxs))
        PillButton(
            text = stringResource(R.string.account_dismiss),
            onClick = onClearLinkNotices,
            style = PillButtonStyle.Ghost,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (state.googleLinkNotice) {
        Spacer(modifier = Modifier.height(PamSpacing.sm))
        NoticeBanner(
            text = stringResource(R.string.account_google_link_done),
            tone = MoneyTone.Income,
        )
        Spacer(modifier = Modifier.height(PamSpacing.xxs))
        PillButton(
            text = stringResource(R.string.account_dismiss),
            onClick = onClearLinkNotices,
            style = PillButtonStyle.Ghost,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    // Gmail is independent of Google SSO: a PAM session, manual rows and Gmail access all keep
    // working when the mailbox is disconnected (requirement: never block the app).
    Spacer(modifier = Modifier.height(PamSpacing.md))
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(PamSpacing.xs)) {
            Text(
                text = stringResource(R.string.account_gmail_title),
                style = TitleL,
                color = OnInk,
            )
            Text(
                text = stringResource(R.string.account_gmail_body),
                style = BodyM,
                color = OnInkMuted,
            )
            PillButton(
                text = stringResource(R.string.account_gmail_action),
                onClick = onOpenGmailLink,
                style = PillButtonStyle.Secondary,
                leadingIcon = Icons.Rounded.MarkEmailRead,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(AccountTestTags.GMAIL_MANAGE),
            )
        }
    }
}
