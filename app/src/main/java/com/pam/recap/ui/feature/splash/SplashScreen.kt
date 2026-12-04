package com.pam.recap.ui.feature.splash

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pam.recap.R
import com.pam.recap.ui.theme.Accent
import com.pam.recap.ui.theme.BankCard
import com.pam.recap.ui.theme.BankCardControl
import com.pam.recap.ui.theme.BankCardMuted
import com.pam.recap.ui.theme.DisplayL
import com.pam.recap.ui.theme.LabelEyebrow
import com.pam.recap.ui.theme.LabelM
import com.pam.recap.ui.theme.LocalReducedMotion
import com.pam.recap.ui.theme.OnAccent
import com.pam.recap.ui.theme.OnBankCard
import com.pam.recap.ui.theme.PamRadius
import com.pam.recap.ui.theme.PamSpacing

/**
 * Stitch 00 Splash: the dark brand field holds the wallet mark, the product name and a thin
 * indeterminate progress track. The host owns the session decision, so this screen never
 * navigates and shows no error state.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BankCard),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(horizontal = PamSpacing.gutter),
        ) {
            Spacer(modifier = Modifier.height(48.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(PamRadius.card))
                        .background(Accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = OnAccent,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Spacer(modifier = Modifier.height(PamSpacing.md))
                Text(
                    text = stringResource(R.string.app_name),
                    style = DisplayL,
                    color = OnBankCard,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xxs))
                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = LabelM,
                    color = BankCardMuted,
                    textAlign = TextAlign.Center,
                )
            }
            SplashProgress()
            Spacer(modifier = Modifier.height(PamSpacing.sm))
            Text(
                text = stringResource(R.string.splash_version),
                style = LabelEyebrow,
                color = BankCardMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = PamSpacing.md),
            )
        }
    }
}

/** 112 x 4 dp track with a half-width accent bar sliding left to right (static when motion is off). */
@Composable
private fun SplashProgress() {
    val trackWidth = 112.dp
    val barWidth = trackWidth / 2
    val reducedMotion = LocalReducedMotion.current
    val shift = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "splash-progress")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "splash-bar",
        )
        animated
    }

    Box(
        modifier = Modifier
            .width(trackWidth)
            .height(4.dp)
            .clip(RoundedCornerShape(PamRadius.pill))
            .background(BankCardControl),
    ) {
        Box(
            modifier = Modifier
                .width(barWidth)
                .fillMaxHeight()
                .offset(x = trackWidth * (shift - 0.5f))
                .clip(RoundedCornerShape(PamRadius.pill))
                .background(Accent),
        )
    }
}
