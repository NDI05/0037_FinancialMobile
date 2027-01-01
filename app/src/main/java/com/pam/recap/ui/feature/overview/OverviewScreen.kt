package com.pam.recap.ui.feature.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pam.recap.R
import com.pam.recap.core.money.Money
import com.pam.recap.domain.model.CategoryTotal
import com.pam.recap.domain.model.ClassifiedKind
import com.pam.recap.domain.model.CoverageStatus
import com.pam.recap.domain.model.Direction
import com.pam.recap.domain.model.MonthlySummary
import com.pam.recap.domain.model.Transaction
import com.pam.recap.ui.components.CategoryGlyph
import com.pam.recap.ui.components.GlassCard
import com.pam.recap.ui.components.GroupedListCard
import com.pam.recap.ui.components.LoadingShimmer
import com.pam.recap.ui.components.MoneyText
import com.pam.recap.ui.components.MoneyTone
import com.pam.recap.ui.components.MonthSelector
import com.pam.recap.ui.components.NoticeBanner
import com.pam.recap.ui.components.PamScaffold
import com.pam.recap.ui.components.PillButton
import com.pam.recap.ui.components.PillButtonStyle
import com.pam.recap.ui.components.TransactionRow
import com.pam.recap.ui.components.categoryColor
import com.pam.recap.ui.components.categoryIcon
import com.pam.recap.ui.feature.status.UpdateStatusTopBarAction
import com.pam.recap.ui.theme.Accent
import com.pam.recap.ui.theme.BodyM
import com.pam.recap.ui.theme.BodyS
import com.pam.recap.ui.theme.DisplayL
import com.pam.recap.ui.theme.HeadlineM
import com.pam.recap.ui.theme.IncomeMint
import com.pam.recap.ui.theme.LabelEyebrow
import com.pam.recap.ui.theme.LabelL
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
import com.pam.recap.ui.util.PamDateFormat
import com.pam.recap.ui.util.appErrorRes
import com.pam.recap.ui.util.categoryLabelRes
import com.pam.recap.ui.util.sourceLabelRes
import com.pam.recap.ui.util.coverageBannerRes
import com.pam.recap.ui.util.directionLabelRes

/**
 * Stitch Ringkasan: centred title with the update-status icon, a compact month pill, one real bank
 * card per active owner bank (expense hero + income drill-down), a six-column category chart and the
 * three latest rows inside one grouped list.
 *
 * The card, category split and recent rows all use the same selected bank, so a tap on a figure
 * opens exactly the rows behind it (FR-78). The month is owned by the view model and swiping only
 * changes the bank.
 */
@Composable
fun OverviewScreen(
    onOpenTransactions: (
        categoryCode: String?,
        monthId: String?,
        direction: Direction?,
        bankId: String?,
    ) -> Unit,
    onOpenTransaction: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OverviewViewModel = hiltViewModel(),
    onOpenBankSettings: () -> Unit = {},
    /** Widget/notification tap: open Ringkasan on the bank and WIB month shown by the widget. */
    initialMonthId: String? = null,
    initialBankId: String? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val month = state.month
    val summary = state.summary
    var initialScopeApplied by rememberSaveable(initialMonthId, initialBankId) {
        mutableStateOf(false)
    }
    LaunchedEffect(initialMonthId, initialBankId, state.isLoading, state.banks, state.cards) {
        if (!initialScopeApplied && !state.isLoading) {
            // applyInitialScope returns false while the requested bank's card is still missing, so
            // a late card load is retried instead of silently falling back to the first bank.
            initialScopeApplied = viewModel.applyInitialScope(initialMonthId, initialBankId)
        }
    }

    PamScaffold(
        modifier = modifier,
        showAurora = false,
        topBar = {
            OverviewTopBar(title = stringResource(R.string.overview_title))
        },
    ) { padding ->
        if (month == null || (state.isLoading && summary == null)) {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                LoadingShimmer(rows = 3)
            }
            return@PamScaffold
        }

        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = PamSpacing.md),
            ) {
                item {
                    // Arrows stop at the rolling-year boundaries; no month outside the window is reachable.
                    val window = viewModel.window()
                    Box(modifier = Modifier.padding(top = PamSpacing.xs)) {
                        MonthSelector(
                            label = month.label(),
                            onPrevious = viewModel::previousMonth,
                            onNext = viewModel::nextMonth,
                            canGoPrevious = window.canGoEarlier(month),
                            canGoNext = window.canGoLater(month),
                            partial = window.isPartial(month),
                        )
                    }
                }

                val error = state.error
                if (error != null) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        OverviewErrorCard(error = error, onRetry = viewModel::retry)
                    }
                }

                if (state.cards.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        val selectedIndex = state.cards
                            .indexOfFirst { it.bankId == state.selectedBankId }
                            .coerceAtLeast(0)
                        val openScope = { direction: Direction?, card: BankCardData ->
                            onOpenTransactions(null, month.id(), direction, card.bankId)
                        }
                        BankCards(
                            cards = state.cards,
                            selectedIndex = selectedIndex,
                            onSelectBank = viewModel::selectBank,
                            onOpenBank = { card -> openScope(null, card) },
                            onOpenExpense = { card -> openScope(Direction.DEBIT, card) },
                            onOpenIncome = { card -> openScope(Direction.CREDIT, card) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (summary != null) {
                        if (summary.hasData) {
                            item {
                                Spacer(modifier = Modifier.height(16.dp))
                                CategoryBreakdown(
                                    summary = summary,
                                    onOpenCategory = { code ->
                                        onOpenTransactions(code, month.id(), null, state.selectedBankId)
                                    },
                                    onSeeAll = {
                                        onOpenTransactions(null, month.id(), null, state.selectedBankId)
                                    },
                                )
                            }
                        } else {
                            item {
                                Spacer(modifier = Modifier.height(24.dp))
                                EmptyMonthCard(coverage = summary.coverage)
                            }
                        }
                    }
                } else if (!state.isLoading && state.needsBankSetup) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        NoBankCard(onOpenBankSettings = onOpenBankSettings)
                    }
                }

                if (state.recent.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(28.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.overview_recent_title),
                                style = TitleM,
                                color = OnInk,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(R.string.action_see_all),
                                style = LabelL,
                                color = OnInkMuted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(PamRadius.sm))
                                    .clickable(role = Role.Button) {
                                        onOpenTransactions(
                                            null,
                                            month.id(),
                                            null,
                                            state.selectedBankId,
                                        )
                                    }
                                    .padding(horizontal = PamSpacing.xs, vertical = PamSpacing.xs),
                            )
                        }
                    }
                    item {
                        GroupedListCard(radius = PamRadius.xl) {
                            state.recent.take(RECENT_ROWS).forEachIndexed { index, transaction ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = OutlineVariant,
                                        modifier = Modifier.padding(start = PamSpacing.md),
                                    )
                                }
                                TransactionRow(
                                    category = transaction.category,
                                    title = transaction.description,
                                    meta = stringResource(categoryLabelRes(transaction)),
                                    amount = transaction.amount,
                                    direction = transaction.direction,
                                    isLowConfidence = transaction.isLowConfidence,
                                    hasUnconfirmedSuggestion = transaction.hasUnconfirmedSuggestion,
                                    sourceLabelRes = transaction.sourceLabelRes(
                                        state.banks.firstOrNull { it.id == transaction.bankId },
                                    ),
                                    currency = transaction.currency,
                                    showCardWrapper = false,
                                    onClick = { onOpenTransaction(transaction.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Centred 20/26 title with the sync/update control on the trailing edge (Stitch Ringkasan). */
@Composable
private fun OverviewTopBar(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = PamSpacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            style = HeadlineM,
            color = OnInk,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 56.dp),
        )
        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
            UpdateStatusTopBarAction()
        }
    }
}

/** Failure notice with the same treatment as Transaksi, shown above the bank carousel. */
@Composable
private fun OverviewErrorCard(error: com.pam.recap.core.result.AppError, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PamSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.transactions_retry_banner_title),
            style = TitleM,
            color = OnInk,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(PamSpacing.xs))
        Text(
            text = stringResource(appErrorRes(error)),
            style = BodyM,
            color = OnInkMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(PamSpacing.md))
        PillButton(
            text = stringResource(R.string.action_retry),
            onClick = onRetry,
            style = PillButtonStyle.Secondary,
        )
    }
}

/** Server scope without an active bank: no fake all-bank card, just the route to add one. */
@Composable
private fun NoBankCard(onOpenBankSettings: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.overview_no_bank_title),
            style = HeadlineM,
            color = OnInk,
        )
        Spacer(modifier = Modifier.height(PamSpacing.xs))
        Text(
            text = stringResource(R.string.overview_no_bank_body),
            style = BodyM,
            color = OnInkMuted,
        )
        Spacer(modifier = Modifier.height(PamSpacing.md))
        PillButton(
            text = stringResource(R.string.overview_manage_banks),
            onClick = onOpenBankSettings,
            style = PillButtonStyle.Primary,
        )
    }
}

/**
 * Stitch category chart: three 56 dp columns, each a percentage label, a 112 dp pill track filled
 * from the bottom, and a category glyph. The strongest category is repeated as the legend row.
 */
@Composable
private fun CategoryBreakdown(
    summary: MonthlySummary,
    onOpenCategory: (String) -> Unit,
    onSeeAll: () -> Unit,
) {
    val expenseTotals = summary.categoryTotals
        .filter { it.category.kind == ClassifiedKind.EXPENSE && !it.amount.isZero }
        .sortedByDescending { it.amount.minor }
        .take(MAX_CATEGORIES)
    val totalExpense = summary.classifiedExpense.minor.toFloat().takeIf { it > 0f }

    val shape = RoundedCornerShape(PamRadius.xl)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 292.dp)
            .clip(shape)
            .background(Surface)
            .border(1.dp, OutlineVariant, shape)
            .padding(PamSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.overview_top_categories),
                style = TitleM,
                color = OnInk,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.overview_analysis_link),
                style = LabelM,
                color = OnInkMuted,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(PamRadius.sm))
                    .clickable(role = Role.Button, onClick = onSeeAll)
                    .padding(horizontal = PamSpacing.xxs, vertical = PamSpacing.xxs),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top,
        ) {
            expenseTotals.forEachIndexed { index, total ->
                val share = totalExpense
                    ?.let { (total.amount.minor.toFloat() / it).coerceIn(0f, 1f) }
                    ?: 0f
                CategoryColumn(
                    total = total,
                    share = share,
                    fill = columnFill(index),
                    highlighted = index == 0,
                    onClick = { onOpenCategory(total.category.code) },
                )
            }
        }
        if (expenseTotals.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = OutlineVariant)
            Spacer(modifier = Modifier.height(8.dp))
            val top = expenseTotals.first()
            val percent = ((top.amount.minor.toFloat() / (totalExpense ?: 1f)) * 100).toInt()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(PamRadius.sm))
                    .clickable(
                        role = Role.Button,
                        onClick = { onOpenCategory(top.category.code) },
                    )
                    .padding(vertical = PamSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = top.serverLabel ?: stringResource(categoryLabelRes(top.category)),
                    style = BodyS,
                    color = OnInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${moneyLabel(top.amount)} · $percent%",
                    style = LabelL,
                    color = OnInk,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CategoryColumn(
    total: CategoryTotal,
    share: Float,
    fill: androidx.compose.ui.graphics.Color,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val percent = (share * 100).toInt()
    Column(
        modifier = Modifier
            .width(COLUMN_WIDTH)
            .clip(RoundedCornerShape(PamRadius.sm))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "$percent%",
            style = LabelEyebrow,
            color = OnInkMuted,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(COLUMN_WIDTH)
                .height(BAR_HEIGHT)
                .clip(RoundedCornerShape(PamRadius.lg))
                .background(SurfaceLow),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(COLUMN_WIDTH - 4.dp)
                    .fillMaxHeight(share.coerceIn(0.02f, 1f))
                    .clip(RoundedCornerShape(PamRadius.lg))
                    .background(fill),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (highlighted) OnInk else SurfaceLow),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = categoryIcon(total.category),
                contentDescription = null,
                tint = if (highlighted) Accent else OnInk,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun columnFill(index: Int) = when (index) {
    0 -> Accent
    1 -> OnInk
    2 -> OnInkMuted
    3 -> OnInkFaint
    else -> OutlineVariant
}

private fun moneyLabel(amount: Money): String = com.pam.recap.core.money.IdrFormatter.format(amount)

/** Explicit marker for a category whose refunds exceeded its spending in this month (C2-4). */
@Composable
private fun RefundBadge() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(PamRadius.pill))
            .background(IncomeMint.copy(alpha = 0.14f))
            .padding(horizontal = PamSpacing.xs, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PamSpacing.xxs),
    ) {
        Icon(
            imageVector = Icons.Rounded.Undo,
            contentDescription = null,
            tint = IncomeMint,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = stringResource(R.string.overview_refund_badge),
            style = LabelM,
            color = IncomeMint,
        )
    }
}

@Composable
private fun EmptyMonthCard(coverage: CoverageStatus) {
    // Absence of matching email is not "no spending"; the import CTA lives in "Status pembaruan".
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.overview_empty_eyebrow),
            style = HeadlineM,
            color = OnInk,
        )
        Spacer(modifier = Modifier.height(PamSpacing.xs))
        Text(
            text = stringResource(coverageBannerRes(coverage)),
            style = BodyM,
            color = OnInkMuted,
        )
    }
}

private val COLUMN_WIDTH = 56.dp
private val BAR_HEIGHT = 112.dp
private const val MAX_CATEGORIES = 3
private const val RECENT_ROWS = 3
