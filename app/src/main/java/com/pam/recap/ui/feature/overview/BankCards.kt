package com.pam.recap.ui.feature.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pam.recap.R
import com.pam.recap.core.money.IdrFormatter
import com.pam.recap.core.money.Money
import com.pam.recap.core.money.PercentChange
import com.pam.recap.core.time.JakartaMonth
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.ui.components.MoneyText
import com.pam.recap.ui.components.MoneyTone
import com.pam.recap.ui.theme.BodyS
import com.pam.recap.ui.theme.DisplayL
import com.pam.recap.ui.theme.ExpenseRose
import com.pam.recap.ui.theme.IncomeMint
import com.pam.recap.ui.theme.LabelM
import com.pam.recap.ui.theme.OnInk
import com.pam.recap.ui.theme.OnInkFaint
import com.pam.recap.ui.theme.OnInkMuted
import com.pam.recap.ui.theme.OutlineVariant
import com.pam.recap.ui.theme.PamRadius
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.Surface
import com.pam.recap.ui.theme.SurfaceLow
import com.pam.recap.ui.theme.TitleL
import com.pam.recap.ui.theme.TitleM
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * One card in the Beranda bank carousel. The amounts are the owner's real per-bank summary for the
 * selected month (FR-77/78/96): gross expense is the hero number, gross income is smaller, net is
 * signed, and a previous-month comparison is present only when the previous scope existed.
 */
data class BankCardData(
    val bankId: String?,
    val bankName: String?,
    val periodLabel: String,
    val expense: Money,
    val income: Money,
    val net: Money,
    val transactionCount: Int,
    val manualOnly: Boolean,
    val hasData: Boolean,
    val comparison: BankCardComparison?,
)

/** Previous-month expense of the same bank scope; null means it was not comparable. */
data class BankCardComparison(
    val previousExpense: Money,
    val change: PercentChange,
)

/**
 * Pure card builder. [bank] is null only for the legacy/offline all-bank card; a server-backed
 * card always carries its owner bank and is built from `summary?bankId=`, never from another bank.
 */
fun buildBankCard(
    bank: BankOption?,
    month: JakartaMonth,
    summary: MonthlySummary,
    previous: MonthlySummary?,
): BankCardData {
    val comparablePrevious = previous?.takeIf { it.hasData }
    val manualOnly = summary.hasData && (
        summary.manualEntryCount >= summary.transactionCount ||
            bank?.isManualOnly == true
        )
    return BankCardData(
        bankId = bank?.id,
        bankName = bank?.displayName,
        periodLabel = month.label(),
        expense = summary.grossOutflow,
        income = summary.grossInflow,
        net = summary.netCashFlow,
        transactionCount = summary.transactionCount,
        manualOnly = manualOnly,
        hasData = summary.hasData,
        comparison = comparablePrevious?.let { prior ->
            BankCardComparison(
                previousExpense = prior.grossOutflow,
                change = PercentChange.of(summary.grossOutflow, prior.grossOutflow),
            )
        },
    )
}

/**
 * FR-98: exactly one card is visible at a time. Swiping changes only the selected bank — the month
 * is owned by the screen, so a carousel move can never silently change the period (FR-78).
 */
@Composable
fun BankCards(
    cards: List<BankCardData>,
    selectedIndex: Int,
    onSelectBank: (BankCardData) -> Unit,
    onOpenBank: (BankCardData) -> Unit,
    onOpenExpense: (BankCardData) -> Unit,
    onOpenIncome: (BankCardData) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (cards.isEmpty()) return
    if (cards.size == 1) {
        BankCard(
            card = cards.first(),
            onOpenBank = { onOpenBank(cards.first()) },
            onOpenExpense = { onOpenExpense(cards.first()) },
            onOpenIncome = { onOpenIncome(cards.first()) },
            modifier = modifier.fillMaxWidth(),
        )
        return
    }

    val initialPage = selectedIndex.coerceIn(cards.indices)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { cards.size })
    val scope = rememberCoroutineScope()

    // A selection made elsewhere (e.g. Transaksi's bank chip, or a restored scope) moves the
    // carousel, while a swipe is published back so all screens agree on one bank.
    LaunchedEffect(selectedIndex, cards.size) {
        val target = selectedIndex.coerceIn(cards.indices)
        if (pagerState.currentPage != target) pagerState.animateScrollToPage(target)
    }
    LaunchedEffect(pagerState, cards) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            cards.getOrNull(page)?.let(onSelectBank)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = PamSpacing.sm,
        ) { page ->
            val card = cards[page]
            BankCard(
                card = card,
                onOpenBank = { onOpenBank(card) },
                onOpenExpense = { onOpenExpense(card) },
                onOpenIncome = { onOpenIncome(card) },
                hasPrevious = page > 0,
                hasNext = page < cards.lastIndex,
                onPrevious = {
                    scope.launch {
                        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                    }
                },
                onNext = {
                    scope.launch {
                        pagerState.animateScrollToPage(
                            (pagerState.currentPage + 1).coerceAtMost(cards.lastIndex),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cards.forEachIndexed { index, card ->
                BankCardDot(
                    selected = pagerState.currentPage == index,
                    label = stringResource(
                        R.string.bank_card_select,
                        card.bankName ?: stringResource(R.string.bank_card_all_banks),
                    ),
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                )
            }
        }
    }
}

/** 6 dp dot inside a 48 x 24 dp touch target (full accessibility width, design-limited height). */
@Composable
private fun BankCardDot(selected: Boolean, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(48.dp)
            .height(24.dp)
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(if (selected) 24.dp else 6.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(PamRadius.pill))
                .background(if (selected) OnInk else OutlineVariant),
        )
    }
}

/**
 * Stitch bank card: header with bank mark and carousel arrows, gross expense as the hero number,
 * gross income smaller on the right, previous-month comparison, signed net and manual coverage.
 */
@Composable
private fun BankCard(
    card: BankCardData,
    onOpenBank: () -> Unit,
    onOpenExpense: () -> Unit,
    onOpenIncome: () -> Unit,
    modifier: Modifier = Modifier,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(PamRadius.xl)
    val bankName = card.bankName ?: stringResource(R.string.bank_card_all_banks)
    Column(
        modifier = modifier
            .heightIn(min = 245.dp)
            .clip(shape)
            .background(Surface)
            .border(1.dp, OutlineVariant, shape)
            .clickable(role = Role.Button, onClick = onOpenBank)
            .padding(PamSpacing.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BankMonogram(bankName)
            Spacer(modifier = Modifier.width(PamSpacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bankName,
                    style = TitleM,
                    color = OnInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = card.periodLabel,
                    style = BodyS,
                    color = OnInkFaint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onPrevious != null && onNext != null) {
                BankArrow(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.bank_card_previous),
                    enabled = hasPrevious,
                    onClick = onPrevious,
                )
                BankArrow(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.bank_card_next),
                    enabled = hasNext,
                    onClick = onNext,
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (!card.hasData) {
            Text(
                text = stringResource(R.string.bank_card_empty),
                style = BodyS,
                color = OnInkMuted,
            )
            Spacer(modifier = Modifier.height(PamSpacing.xs))
            Text(
                text = stringResource(R.string.bank_card_empty_hint),
                style = BodyS,
                color = OnInkFaint,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Button, onClick = onOpenExpense),
                ) {
                    Text(
                        text = stringResource(R.string.overview_expense_gross),
                        style = LabelM,
                        color = OnInkMuted,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    MoneyText(
                        amount = card.expense,
                        tone = MoneyTone.Neutral,
                        style = DisplayL,
                    )
                }
                Column(
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onOpenIncome)
                        .padding(start = PamSpacing.sm),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = stringResource(R.string.overview_income_gross),
                        style = LabelM,
                        color = OnInkMuted,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    MoneyText(amount = card.income, tone = MoneyTone.Income, style = TitleL)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pluralStringResource(
                        R.plurals.overview_recorded_count,
                        card.transactionCount,
                        card.transactionCount,
                    ),
                    style = BodyS,
                    color = OnInkFaint,
                )
                if (card.manualOnly) {
                    Spacer(modifier = Modifier.width(PamSpacing.xs))
                    Text(
                        text = stringResource(R.string.bank_card_manual_only),
                        style = LabelM,
                        color = OnInkMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(PamRadius.pill))
                            .background(SurfaceLow)
                            .padding(horizontal = PamSpacing.xs, vertical = 2.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(PamSpacing.md))
        HorizontalDivider(color = OutlineVariant)

        if (card.hasData) {
            ComparisonLine(card)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable(role = Role.Button, onClick = onOpenBank),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.overview_net_signed),
                    style = LabelM,
                    color = OnInkMuted,
                    modifier = Modifier.weight(1f),
                )
                MoneyText(
                    amount = card.net.absolute,
                    tone = when {
                        card.net.isPositive -> MoneyTone.Income
                        card.net.isNegative -> MoneyTone.Expense
                        else -> MoneyTone.Neutral
                    },
                    style = TitleL,
                    prefix = when {
                        card.net.isPositive -> "+"
                        card.net.isNegative -> "−"
                        else -> null
                    },
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = OnInkFaint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Comparison colour follows the expense delta, never the net sign (FR-97). */
@Composable
private fun ComparisonLine(card: BankCardData) {
    val comparison = card.comparison
    val label: String
    val color: Color
    when {
        comparison == null -> {
            label = stringResource(R.string.bank_card_comparison_unavailable)
            color = OnInkMuted
        }

        comparison.change is PercentChange.Value -> {
            val points = abs((comparison.change as PercentChange.Value).percent).roundToInt()
            val percent = if ((comparison.change as PercentChange.Value).isDecrease) {
                stringResource(R.string.percent_decrease, points)
            } else {
                stringResource(R.string.percent_increase, points)
            }
            label = stringResource(R.string.bank_card_comparison_expense, percent)
            color = if (points == 0) OnInkMuted else if (
                (comparison.change as PercentChange.Value).isIncrease
            ) {
                ExpenseRose
            } else {
                IncomeMint
            }
        }

        else -> {
            val delta = card.expense - comparison.previousExpense
            label = stringResource(
                R.string.bank_card_comparison_expense,
                signedMoney(delta),
            )
            color = if (delta.isZero) OnInkMuted else if (delta.isPositive) ExpenseRose else IncomeMint
        }
    }
    Text(
        text = label,
        style = BodyS,
        color = color,
        modifier = Modifier.padding(vertical = PamSpacing.xxs),
    )
}

private fun signedMoney(amount: Money): String = when {
    amount.isZero -> IdrFormatter.format(Money.ZERO)
    amount.isPositive -> "+" + IdrFormatter.format(amount)
    else -> "−" + IdrFormatter.format(amount.absolute)
}

@Composable
private fun BankArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(32.dp),
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = OnInk,
            disabledContentColor = OnInkFaint.copy(alpha = 0.38f),
        ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun BankMonogram(bankName: String) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(PamRadius.md))
            .background(SurfaceLow),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = bankName.take(1).uppercase(Locale.getDefault()),
            style = TitleM,
            color = OnInk,
        )
    }
}
