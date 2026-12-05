package com.pam.recap.ui.feature.overview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import com.pam.recap.ui.theme.Accent
import com.pam.recap.ui.theme.BankCard
import com.pam.recap.ui.theme.BankCardControl
import com.pam.recap.ui.theme.BankCardIncome
import com.pam.recap.ui.theme.BankCardMuted
import com.pam.recap.ui.theme.BankCardNegative
import com.pam.recap.ui.theme.BankCardPositive
import com.pam.recap.ui.theme.BodyS
import com.pam.recap.ui.theme.DisplayL
import com.pam.recap.ui.theme.HeadlineM
import com.pam.recap.ui.theme.LabelEyebrow
import com.pam.recap.ui.theme.LabelM
import com.pam.recap.ui.theme.OnAccent
import com.pam.recap.ui.theme.OnBankCard
import com.pam.recap.ui.theme.PamRadius
import com.pam.recap.ui.theme.PamSpacing
import com.pam.recap.ui.theme.TitleM
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * One card in the Beranda bank carousel. The amounts are the owner's real per-bank summary for the
 * selected month (FR-77/78/96): gross outflow is the hero number, gross inflow is smaller, net is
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
 * True when [page] is the settle of a programmatic `scrollToPage`, not an owner swipe. Publishing
 * that echo wrote the pre-tap page back into the shared bank scope and made a cold widget tap
 * bounce between Jago and Mandiri (Xiaomi, 5 Dec 2026).
 */
internal fun isProgrammaticEcho(page: Int, programmaticTarget: Int?): Boolean =
    programmaticTarget != null && page == programmaticTarget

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
            pageIndex = 0,
            pageCount = 1,
            modifier = modifier.fillMaxWidth(),
        )
        return
    }

    val initialPage = selectedIndex.coerceIn(cards.indices)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { cards.size })

    // A selection made elsewhere (e.g. Transaksi's bank chip, or a restored scope) moves the
    // carousel, while a swipe is published back so all screens agree on one bank. Snap instead of
    // animating: a cancelled animation used to leave the pager half-way between two cards after a
    // widget tap (Xiaomi, 5 Dec 2026).
    //
    // Only a swipe may publish. The pager also settles on the page this effect scrolls to, and
    // publishing that echo wrote the pre-tap page back into the shared scope. On a cold widget tap
    // that loop flipped Ringkasan from Jago to Mandiri and back every ~100 ms (Xiaomi, 5 Dec 2026).
    var programmaticTarget by remember { mutableStateOf<Int?>(initialPage) }
    LaunchedEffect(selectedIndex, cards.size) {
        val target = selectedIndex.coerceIn(cards.indices)
        if (pagerState.currentPage != target) {
            programmaticTarget = target
            pagerState.scrollToPage(target)
        }
    }
    LaunchedEffect(pagerState, cards) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (isProgrammaticEcho(page, programmaticTarget)) {
                // The echo of our own scroll, not an owner swipe.
                programmaticTarget = null
                return@collect
            }
            cards.getOrNull(page)?.let(onSelectBank)
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxWidth(),
        pageSpacing = PamSpacing.sm,
    ) { page ->
        val card = cards[page]
        BankCard(
            card = card,
            onOpenBank = { onOpenBank(card) },
            onOpenExpense = { onOpenExpense(card) },
            onOpenIncome = { onOpenIncome(card) },
            pageIndex = page,
            pageCount = cards.size,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Stitch bank card: dark `#202419` surface with concentric arcs, an accent monogram, outflow as the
 * hero number, inflow smaller on the right, the signed net line and manual coverage.
 */
@Composable
private fun BankCard(
    card: BankCardData,
    onOpenBank: () -> Unit,
    onOpenExpense: () -> Unit,
    onOpenIncome: () -> Unit,
    modifier: Modifier = Modifier,
    pageIndex: Int = 0,
    pageCount: Int = 1,
) {
    val shape = RoundedCornerShape(PamRadius.bankCard)
    val bankName = card.bankName ?: stringResource(R.string.bank_card_all_banks)
    Box(
        modifier = modifier
            .heightIn(min = 245.dp)
            .clip(shape)
            .background(BankCard)
            .clickable(role = Role.Button, onClick = onOpenBank),
    ) {
        BankCardArcs(modifier = Modifier.matchParentSize())
        Column(modifier = Modifier.padding(PamSpacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BankMonogram(bankName)
                Spacer(modifier = Modifier.width(PamSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bankName,
                        style = TitleM,
                        color = OnBankCard,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = card.periodLabel,
                        style = BodyS,
                        color = BankCardMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (pageCount > 1) {
                    BankArrow(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = stringResource(R.string.bank_card_previous),
                        enabled = pageIndex > 0,
                        onClick = onOpenBank,
                    )
                    BankArrow(
                        icon = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.bank_card_next),
                        enabled = pageIndex < pageCount - 1,
                        onClick = onOpenBank,
                    )
                }
            }

            Spacer(modifier = Modifier.height(PamSpacing.lg))

            if (!card.hasData) {
                Text(
                    text = stringResource(R.string.bank_card_empty),
                    style = BodyS,
                    color = BankCardMuted,
                )
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                Text(
                    text = stringResource(R.string.bank_card_empty_hint),
                    style = BodyS,
                    color = BankCardMuted,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(PamRadius.control))
                            .clickable(role = Role.Button, onClick = onOpenExpense),
                    ) {
                        Text(
                            text = stringResource(R.string.overview_expense_gross),
                            style = LabelM,
                            color = BankCardMuted,
                        )
                        Spacer(modifier = Modifier.height(PamSpacing.xxs))
                        MoneyText(
                            amount = card.expense,
                            color = OnBankCard,
                            style = DisplayL,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(PamRadius.control))
                            .clickable(role = Role.Button, onClick = onOpenIncome)
                            .padding(start = PamSpacing.sm),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = stringResource(R.string.overview_income_gross),
                            style = LabelEyebrow,
                            color = BankCardMuted,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        MoneyText(
                            amount = card.income,
                            color = BankCardIncome,
                            style = TitleM,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.overview_recorded_count,
                            card.transactionCount,
                            card.transactionCount,
                        ),
                        style = BodyS,
                        color = BankCardMuted,
                    )
                    if (card.manualOnly) {
                        Spacer(modifier = Modifier.width(PamSpacing.xs))
                        Text(
                            text = stringResource(R.string.bank_card_manual_only),
                            style = LabelM,
                            color = OnBankCard,
                            modifier = Modifier
                                .clip(RoundedCornerShape(PamRadius.pill))
                                .background(BankCardControl)
                                .padding(horizontal = PamSpacing.xs, vertical = 2.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(PamSpacing.md))
            HorizontalDivider(color = BankCardControl)

            if (card.hasData) {
                ComparisonLine(card)
                NetLine(card = card, onOpenBank = onOpenBank)
            }

            if (pageCount > 1) {
                Spacer(modifier = Modifier.height(PamSpacing.xs))
                BankDots(activeIndex = pageIndex, count = pageCount)
            }
        }
    }
}

/** Two subtle `#C4DCBF` rings anchored to the card's top-right corner. */
@Composable
private fun BankCardArcs(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.92f, size.height * 0.08f)
        drawCircle(
            color = BankCardIncome.copy(alpha = 0.22f),
            radius = size.width * 0.44f,
            center = center,
            style = Stroke(width = 1.2.dp.toPx()),
        )
        drawCircle(
            color = BankCardIncome.copy(alpha = 0.16f),
            radius = size.width * 0.64f,
            center = center,
            style = Stroke(width = 0.8.dp.toPx()),
        )
    }
}

/** Active dot is a 20 x 6 dp accent capsule; the others are 6 dp controls. */
@Composable
private fun BankDots(activeIndex: Int, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .width(if (index == activeIndex) 20.dp else 6.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(PamRadius.pill))
                    .background(if (index == activeIndex) Accent else BankCardControl),
            )
        }
    }
}

/** Net cash flow with an explicit sign and a tone that is never carried by colour alone. */
@Composable
private fun NetLine(card: BankCardData, onOpenBank: () -> Unit) {
    val netColor = when {
        card.net.isPositive -> BankCardPositive
        card.net.isNegative -> BankCardNegative
        else -> OnBankCard
    }
    val prefix = when {
        card.net.isPositive -> "+"
        card.net.isNegative -> "−"
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(PamRadius.control))
            .clickable(role = Role.Button, onClick = onOpenBank),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.overview_net_signed),
            style = LabelM,
            color = BankCardMuted,
            modifier = Modifier.weight(1f),
        )
        if (prefix != null) {
            Text(text = prefix, style = HeadlineM, color = netColor)
            Spacer(modifier = Modifier.width(2.dp))
        }
        MoneyText(
            amount = card.net.absolute,
            color = netColor,
            style = HeadlineM,
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = BankCardMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Comparison colour follows the outflow delta, never the net sign (FR-97). */
@Composable
private fun ComparisonLine(card: BankCardData) {
    val comparison = card.comparison ?: return
    val label: String
    val color: Color
    when (comparison.change) {
        is PercentChange.Value -> {
            val points = abs(comparison.change.percent).roundToInt()
            val percent = if (comparison.change.isDecrease) {
                stringResource(R.string.percent_decrease, points)
            } else {
                stringResource(R.string.percent_increase, points)
            }
            label = stringResource(R.string.bank_card_comparison_expense, percent)
            color = when {
                points == 0 -> BankCardMuted
                comparison.change.isIncrease -> BankCardNegative
                else -> BankCardPositive
            }
        }

        else -> {
            val delta = card.expense - comparison.previousExpense
            label = stringResource(
                R.string.bank_card_comparison_expense,
                signedMoney(delta),
            )
            color = when {
                delta.isZero -> BankCardMuted
                delta.isPositive -> BankCardNegative
                else -> BankCardPositive
            }
        }
    }
    Text(
        text = label,
        style = BodyS,
        color = color,
        modifier = Modifier.padding(vertical = PamSpacing.xs),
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
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(RoundedCornerShape(PamRadius.control))
            .background(BankCardControl)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OnBankCard.copy(alpha = if (enabled) 1f else 0.38f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun BankMonogram(bankName: String) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(PamRadius.control))
            .background(Accent)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = bankName.take(1).uppercase(Locale.getDefault()),
            style = TitleM,
            color = OnAccent,
        )
    }
}
