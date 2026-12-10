package com.pam.recap.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.pam.recap.R
import com.pam.recap.data.notification.PamPendingNavigation
import com.pam.recap.data.notification.PamPendingTarget
import com.pam.recap.ui.components.BottomNavBar
import com.pam.recap.ui.components.BottomNavItem
import com.pam.recap.ui.feature.analysis.AnalysisScreen
import com.pam.recap.ui.feature.auth.AuthScreen
import com.pam.recap.ui.feature.category.CategoryManagementScreen
import com.pam.recap.ui.feature.consent.ConsentScreen
import com.pam.recap.ui.feature.entry.ManualEntryScreen
import com.pam.recap.domain.model.GmailLinkResult
import com.pam.recap.ui.feature.gmail.GmailConnectScreen
import com.pam.recap.ui.feature.gmail.GmailLinkScreen
import com.pam.recap.ui.feature.onboarding.OnboardingScreen
import com.pam.recap.ui.feature.overview.OverviewScreen
import com.pam.recap.ui.feature.settings.DataDeletionScreen
import com.pam.recap.ui.feature.settings.DeletionStatusScreen
import com.pam.recap.ui.feature.settings.BankSettingsScreen
import com.pam.recap.ui.feature.settings.SettingsScreen
import com.pam.recap.ui.feature.splash.SplashScreen
import com.pam.recap.ui.feature.transactions.TransactionDetailScreen
import com.pam.recap.ui.feature.transactions.TransactionsScreen
import com.pam.recap.ui.feature.account.AccountScreen
import com.pam.recap.ui.push.PushRegistrationViewModel
import com.pam.recap.ui.session.GateState
import com.pam.recap.ui.session.SessionGateViewModel

/**
 * The whole graph plus the auth gate and the floating bottom bar.
 *
 * Gate rule (FR-01/FR-81/FR-82): splash checks the session; no session → Daftar/Masuk; an
 * incomplete Google identity → bank onboarding; a full session → Ringkasan. Gmail is optional and
 * is the second Daftar step, never a blocking gate. The bar only appears on the four top-level
 * tabs, never on detail or flow screens.
 */
@Composable
fun PamNavHost(
    modifier: Modifier = Modifier,
    /** Result of the `pam://gmail/connected` deep link, parsed by MainActivity. */
    gmailLinkResult: GmailLinkResult? = null,
    onGmailLinkHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    // The status sheet lives above this graph, so "Tautkan ulang Gmail" arrives as an event.
    val gmailLinkOpener = LocalGmailLinkOpener.current
    LaunchedEffect(gmailLinkOpener) {
        gmailLinkOpener?.requests?.collect {
            navController.navigate(PamDestination.GmailLink())
        }
    }
    val gateViewModel: SessionGateViewModel = hiltViewModel()
    val gate by gateViewModel.state.collectAsStateWithLifecycle()
    val pushRegistration: PushRegistrationViewModel = hiltViewModel()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = gate is GateState.Ready && destination.isTopLevel()

    LaunchedEffect(gate, destination) {
        // A cold widget launch starts on Splash. The parked widget scope is folded into the gate
        // redirect, but it stays parked until a real screen exists. Consuming it here used to let
        // a later gate emission (still on Splash/Welcome) replace the scoped Ringkasan with a bare
        // one; replaceWith is single-top, so that silently dropped bank/month. The redirect reads
        // the live destination rather than the composition snapshot for the same reason.
        val liveDestination = navController.currentBackStackEntry?.destination ?: destination
        val pending = PamPendingNavigation.peek()
        entryRedirect(gate, liveDestination, pending)?.let { redirect ->
            navController.replaceWith(redirect)
            // The redirect has already applied the parked widget scope to the entry. Consume it
            // here so the warm-tap poll below does not replace the same Ringkasan a second time
            // on a cold launch.
            if (pending is PamPendingTarget.Overview && redirect is PamDestination.Overview) {
                PamPendingNavigation.clear()
            }
        }
    }

    // A previously opted-in install refreshes its server preference/device row after sign-in. With
    // no Firebase project configured the install is still recorded without a token; configured
    // builds send the real FCM token through the same coordinator.
    LaunchedEffect(gate) {
        (gate as? GateState.Ready)?.let { pushRegistration.syncIfEnabled(it.session.ownerId) }
    }

    // CR-010: widget/notification taps are validated by MainActivity and parked here. The graph
    // itself stays unchanged; targets are applied only once the session gate is Ready.
    LaunchedEffect(gate, destination) {
        if (gate is GateState.NeedsSignIn) {
            // A cold session restore can emit NeedsSignIn for a moment before the stored session
            // is read. A widget target carries only a bank key and a month, so keep it parked and
            // let the sign-in redirect apply it once the gate is Ready. Notification targets still
            // must not cross an account boundary, so they are cleared here.
            if (PamPendingNavigation.peek() !is PamPendingTarget.Overview) {
                PamPendingNavigation.clear()
            }
            return@LaunchedEffect
        }
        // A cold launch starts at Loading. Keep the pending target until the gate resolves; only a
        // definitive signed-out state clears it. This is what lets a tap on a system-tray FCM
        // notification open the safe Transaksi list after the process was closed.
        if (gate !is GateState.Ready) return@LaunchedEffect
        // The gate redirect owns the move out of Splash/Welcome and folds in a parked widget
        // scope. The poll must still wait for a real screen: consuming a notification target
        // before the redirect lands would let the redirect replace its route. Once a real screen
        // exists, delivery is exactly-once through the retained slot.
        if (destination == null || destination.isSplash() || destination.isWelcome()) {
            return@LaunchedEffect
        }
        fun openPending(target: PamPendingTarget) {
            when (target) {
                is PamPendingTarget.Overview -> {
                    val requested = PamDestination.Overview(
                        monthId = target.monthId,
                        bank = target.bank,
                    )
                    // A widget tap must re-apply its bank even when the route arguments already
                    // match. The route args are the initial scope, not the live card: the owner
                    // can swipe to another bank without changing them, so comparing args skipped
                    // the tap and left the swiped bank on screen (Xiaomi warm tap, 5 Dec 2026).
                    // Force a fresh entry so applyInitialScope runs again.
                    navController.replaceWith(requested, forceNewEntry = true)
                }
                is PamPendingTarget.TransactionDetail -> navController.navigate(
                    PamDestination.TransactionDetail(target.transactionId),
                )
                // A group/fallback opens the single Transaksi route on the month it can show.
                is PamPendingTarget.Transactions -> navController.navigate(
                    PamDestination.Transactions(),
                )
                PamPendingTarget.SignIn -> Unit
            }
        }
        // Delivery is polled from the single retained slot. A SharedFlow-only collector can drop a
        // target emitted between consume() and collection start, and a replaying flow can redeliver
        // a stale deep link when the activity is recreated. Polling + consume() is exactly-once and
        // the non-Ready branch clears targets so a logged-out intent cannot replay for another owner.
        while (true) {
            PamPendingNavigation.consume()?.let { target ->
                openPending(target)
            }
            delay(250)
        }
    }

    // The browser returns through the pam://gmail/connected deep link. Only navigate once the gate
    // is Ready, otherwise the redirect would immediately replace the target screen.
    LaunchedEffect(gmailLinkResult, gate) {
        val result = gmailLinkResult ?: return@LaunchedEffect
        if (gate !is GateState.Ready) return@LaunchedEffect
        navController.navigate(
            PamDestination.GmailLink(status = if (result.success) "success" else "error",
                reason = result.reason),
        ) {
            // The callback replaces the screen that opened the browser, so Back returns to the
            // screen before it instead of showing a stale "Hubungkan Gmail" card.
            popUpTo<PamDestination.GmailLink> { inclusive = true }
            launchSingleTop = true
        }
        onGmailLinkHandled()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // The bar is a layout sibling of the graph, not a floating overlay. Screens then end
        // above it automatically — at every font scale and with any navigation-bar inset — so no
        // screen has to guess a bottom padding that a taller bar could outgrow.
        Column(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = PamDestination.Splash,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                enterTransition = {
                    fadeIn(tween(durationMillis = 260)) +
                        slideInVertically(tween(durationMillis = 260)) { height -> height / 40 }
                },
                exitTransition = { fadeOut(tween(durationMillis = 160)) },
                popEnterTransition = {
                    fadeIn(tween(durationMillis = 200)) +
                        slideInVertically(tween(durationMillis = 200)) { height -> -(height / 40) }
                },
                popExitTransition = { fadeOut(tween(durationMillis = 160)) },
            ) {
                composable<PamDestination.Splash> {
                    SplashScreen()
                }

                composable<PamDestination.Welcome> {
                    // R-08: the status route carries no receipt and no owner. The view model
                    // re-checks the stored receipt's provenance when the screen opens, so a route
                    // restored later cannot expose another account's status. Back returns here.
                    AuthScreen(
                        onOpenDeletionStatus = {
                            navController.navigate(PamDestination.DeletionStatus())
                        },
                    )
                }

                // Signed-in account editor from Settings. There is no pre-session account route:
                // Google entry is the Welcome screen and the password form is retired (FR-51).
                composable<PamDestination.AccountSettings> {
                    AccountScreen(
                        onBack = { navController.popBackStack() },
                        onOpenGmailLink = { navController.navigate(PamDestination.GmailLink()) },
                    )
                }

                composable<PamDestination.Onboarding> {
                    OnboardingScreen(
                        onCompleted = { connect ->
                            if (connect) {
                                navController.navigate(PamDestination.GmailLink(autoStart = true)) {
                                    popUpTo(PamDestination.Onboarding) { inclusive = true }
                                }
                            } else {
                                navController.replaceWith(PamDestination.Overview())
                            }
                        },
                    )
                }

                composable<PamDestination.Consent> {
                    ConsentScreen(
                        onFinished = {
                            if (!navController.popBackStack()) {
                                navController.replaceWith(PamDestination.Overview())
                            }
                        },
                    )
                }

                composable<PamDestination.GmailLink> { entry ->
                    val args = entry.toRoute<PamDestination.GmailLink>()
                    GmailLinkScreen(
                        onBack = {
                            if (!navController.popBackStack()) {
                                navController.replaceWith(PamDestination.Overview())
                            }
                        },
                        statusArg = args.status,
                        reasonArg = args.reason,
                        autoStart = args.autoStart,
                    )
                }

                composable<PamDestination.GmailConnect> {
                    GmailConnectScreen(
                        onBack = { navController.popBackStack() },
                        onOpenConsent = { navController.navigate(PamDestination.Consent) },
                    )
                }

                composable<PamDestination.Overview> { entry ->
                    val args = entry.toRoute<PamDestination.Overview>()
                    android.util.Log.d("PamDeepLink", "compose overview entry=${entry.id} args=$args")
                    OverviewScreen(
                        onOpenTransactions = { categoryCode, monthId, direction, bankId ->
                            navController.navigate(
                                PamDestination.Transactions(
                                    categoryCode = categoryCode,
                                    monthId = monthId,
                                    direction = direction?.name,
                                    bank = bankId,
                                ),
                            )
                        },
                        onOpenTransaction = { id ->
                            navController.navigate(PamDestination.TransactionDetail(id))
                        },
                        onOpenBankSettings = { navController.navigate(PamDestination.BankSettings) },
                        initialMonthId = args.monthId,
                        initialBankId = args.bank,
                    )
                }

                composable<PamDestination.Transactions> { entry ->
                    val args = entry.toRoute<PamDestination.Transactions>()
                    // A tab tap lands on the bare route; a drill-down carries a filter, and only the
                    // drill-down gets a back well (C2-2).
                    val openedAsDrillDown = args.isDrillDown()
                    // FR-26 follow-up: the manual form publishes the saved row's month on the way back.
                    val savedMonthId by entry.savedStateHandle
                        .getStateFlow<String?>(MANUAL_SAVE_MONTH_KEY, null)
                        .collectAsStateWithLifecycle()
                    TransactionsScreen(
                        onOpenTransaction = { id ->
                            navController.navigate(PamDestination.TransactionDetail(id))
                        },
                        onOpenManualEntry = { navController.navigate(PamDestination.ManualEntry()) },
                        onBack = if (openedAsDrillDown) {
                            { navController.popBackStack() }
                        } else {
                            null
                        },
                        savedMonthId = savedMonthId,
                        onSavedMonthHandled = { entry.savedStateHandle.remove<String>(MANUAL_SAVE_MONTH_KEY) },
                        onOpenSettings = { navController.navigate(PamDestination.Settings) },
                    )
                }

                composable<PamDestination.TransactionDetail> {
                    TransactionDetailScreen(onBack = { navController.popBackStack() })
                }

                composable<PamDestination.ManualEntry> {
                    ManualEntryScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { savedMonthId ->
                            navController.publishManualSaveMonth(savedMonthId)
                            navController.popBackStack()
                        },
                    )
                }

                composable<PamDestination.Analysis> {
                    AnalysisScreen(
                        onOpenConsent = { navController.navigate(PamDestination.Consent) },
                    )
                }

                composable<PamDestination.Settings> {
                    SettingsScreen(
                        onOpenBanks = { navController.navigate(PamDestination.BankSettings) },
                        onOpenCategories = { navController.navigate(PamDestination.CategoryManagement) },
                        onOpenDeletion = { navController.navigate(PamDestination.DataDeletion) },
                        onOpenAccount = { navController.navigate(PamDestination.AccountSettings) },
                        // R-08 follow-up: no receipt argument, so the view model reads the wrapped
                        // receipt for this owner. Read-only — no new request is sent.
                        onOpenDeletionStatus = { ownerId ->
                            navController.navigate(PamDestination.DeletionStatus(ownerId = ownerId))
                        },
                        onSignedOut = { navController.replaceWith(PamDestination.Welcome) },
                    )
                }

                composable<PamDestination.BankSettings> {
                    BankSettingsScreen(onBack = { navController.popBackStack() })
                }

                composable<PamDestination.CategoryManagement> {
                    CategoryManagementScreen(onBack = { navController.popBackStack() })
                }

                composable<PamDestination.DataDeletion> {
                    DataDeletionScreen(
                        onBack = { navController.popBackStack() },
                        onDeleted = { receipt ->
                            if (receipt != null) {
                                navController.replaceWith(PamDestination.DeletionStatus(receipt))
                            } else {
                                navController.replaceWith(PamDestination.Welcome)
                            }
                        },
                    )
                }

                composable<PamDestination.DeletionStatus> {
                    DeletionStatusScreen(
                        // The 202 path replaces the whole stack, so there is nothing to pop and it
                        // still lands on Welcome. Re-entered from Settings, back returns to Settings
                        // instead of looking like a sign-out the owner never asked for.
                        onBackToSignIn = {
                            if (!navController.popBackStack()) {
                                navController.replaceWith(PamDestination.Welcome)
                            }
                        },
                    )
                }
            }

            if (showBottomBar) {
                BottomNavBar(
                    items = bottomItems(destination),
                    onSelect = { key -> navController.navigateTabFor(key) },
                    modifier = Modifier.windowInsetsPadding(
                        androidx.compose.foundation.layout.WindowInsets.navigationBars,
                    ),
                )
            }
        }
    }
}

@Composable
private fun bottomItems(destination: NavDestination?): List<BottomNavItem> = listOf(
    BottomNavItem(
        key = PamDestination.TAB_OVERVIEW,
        label = stringResource(R.string.nav_overview),
        icon = Icons.Rounded.Home,
        selected = destination.isOverview(),
    ),
    BottomNavItem(
        key = PamDestination.TAB_TRANSACTIONS,
        label = stringResource(R.string.nav_transactions),
        icon = Icons.Rounded.ReceiptLong,
        selected = destination.isTransactions(),
    ),
    BottomNavItem(
        key = PamDestination.TAB_ANALYSIS,
        label = stringResource(R.string.nav_analysis),
        icon = Icons.Rounded.BarChart,
        selected = destination.isAnalysis(),
    ),
    BottomNavItem(
        key = PamDestination.TAB_SETTINGS,
        label = stringResource(R.string.nav_settings),
        icon = Icons.Rounded.Settings,
        selected = destination.isSettings(),
    ),
)

/**
 * The single gate decision: given the resolved gate and the destination currently on top, where
 * (if anywhere) the graph must move. Keeping it pure makes the splash/auth/onboarding routing
 * testable without a Hilt graph.
 *
 * The rules are a closed set: while loading only Splash is allowed; without a session only the
 * auth screen; with an onboarding session only Daftar; with a full session the entry screens are
 * replaced by Ringkasan. A screen added later is gated automatically instead of leaking through.
 */
internal fun gateRedirect(gate: GateState, destination: NavDestination?): PamDestination? = when (gate) {
    GateState.Loading ->
        if (destination != null && !destination.isSplash()) PamDestination.Splash else null

    GateState.NeedsSignIn ->
        // Any protected page is replaced so Back can never restore a signed-out shell. The
        // deletion surfaces are the exception: a 202 revokes the session while their public
        // receipt screen is the required next surface (R-08).
        if (destination == null || !(
                destination.isWelcome() ||
                    destination.isDataDeletion() ||
                    destination.isDeletionStatus()
                )
        ) {
            PamDestination.Welcome
        } else {
            null
        }

    is GateState.NeedsOnboarding ->
        // The Google identity exists but no bank is saved yet. Daftar is the only allowed page:
        // every other route needs the full-scope token that completion mints.
        if (destination == null || !destination.isOnboarding()) {
            PamDestination.Onboarding
        } else {
            null
        }

    is GateState.Ready ->
        // Sign-in/registration is done: leave the entry screens. Consent is deliberately NOT
        // included — it is a reachable editor (grant/withdraw Gmail) from Settings and Analysis.
        if (destination == null || destination.isSplash() || destination.isWelcome()) {
            PamDestination.Overview()
        } else {
            null
        }
}

/**
 * [gateRedirect] with the parked widget scope folded in.
 *
 * A cold widget tap parks `Overview(bank, month)` and then the gate wants to leave Splash. Sending
 * the bare [gateRedirect] result would open Ringkasan on the owner's last scope and the parked
 * target would later be applied on top (or, worse, the two single-top replacements fight). When the
 * gate's move is exactly the entry to Ringkasan, the parked scope is the entry instead. Anything
 * else (auth, onboarding, loading) keeps the plain redirect and leaves the target parked.
 */
internal fun entryRedirect(
    gate: GateState,
    destination: NavDestination?,
    pending: PamPendingTarget?,
): PamDestination? {
    val redirect = gateRedirect(gate, destination) ?: return null
    if (redirect !is PamDestination.Overview) return redirect
    val scoped = pending as? PamPendingTarget.Overview ?: return redirect
    return PamDestination.Overview(monthId = scoped.monthId, bank = scoped.bank)
}

private fun NavDestination?.isTopLevel(): Boolean =
    isOverview() || isTransactions() || isAnalysis() || isSettings()


private fun NavDestination?.isOnboarding(): Boolean =
    this?.hasRoute<PamDestination.Onboarding>() == true

private fun NavDestination?.isWelcome(): Boolean = this?.hasRoute<PamDestination.Welcome>() == true

private fun NavDestination?.isSplash(): Boolean = this?.hasRoute<PamDestination.Splash>() == true

private fun NavDestination?.isDataDeletion(): Boolean =
    this?.hasRoute<PamDestination.DataDeletion>() == true

private fun NavDestination?.isDeletionStatus(): Boolean =
    this?.hasRoute<PamDestination.DeletionStatus>() == true


private fun NavDestination?.isOverview(): Boolean = this?.hasRoute<PamDestination.Overview>() == true

private fun NavDestination?.isTransactions(): Boolean = this?.hasRoute<PamDestination.Transactions>() == true

private fun NavDestination?.isAnalysis(): Boolean = this?.hasRoute<PamDestination.Analysis>() == true

private fun NavDestination?.isSettings(): Boolean = this?.hasRoute<PamDestination.Settings>() == true

internal fun NavHostController.replaceWith(
    destination: PamDestination,
    forceNewEntry: Boolean = false,
) {
    navigate(destination) {
        popUpTo(0) { inclusive = true }
        // A forced replace must create a new entry even when the destination arguments match, so
        // the screen's rememberSaveable scope flag and LaunchedEffect run again. A plain replace
        // stays single-top to avoid stacking duplicate screens.
        launchSingleTop = !forceNewEntry
    }
}

/**
 * A bottom-bar tap is a top-level move, never a stack restore.
 *
 * The previous contract used `popUpTo(Overview) { saveState = true }` + `restoreState = true` for
 * every tab. Because the tab route and the drill-down route share one destination pattern
 * (`Transactions` with optional arguments), the saved state of a drill-down could be restored for
 * a bare tab tap: the bar then re-showed the filtered list, and "Ringkasan" landed on that saved
 * stack instead of the overview (UAT 24 Nov, S2.P0). Dropping save/restore keeps one entry per
 * top-level destination, so the tab indicator and the visible screen always agree.
 */
private fun NavHostController.navigateTab(destination: PamDestination) {
    val spec = tabNavigationSpec(destination)
    navigate(destination) {
        popUpTo(spec.popUpTo) { inclusive = spec.popUpToInclusive }
        launchSingleTop = spec.launchSingleTop
    }
}

/** Pure part of [navigateTab], so the "never restore a drill-down" rule is unit-testable. */
internal data class TabNavigationSpec(
    val popUpTo: PamDestination,
    val popUpToInclusive: Boolean,
    val launchSingleTop: Boolean,
)

internal fun tabNavigationSpec(target: PamDestination): TabNavigationSpec = TabNavigationSpec(
    popUpTo = PamDestination.Overview(),
    popUpToInclusive = false,
    launchSingleTop = true,
)

private fun NavHostController.navigateTabFor(key: String) {
    tabTargetFor(key)?.let(::navigateTab)
}

/** Maps a bottom-bar key to its top-level destination; `null` for an unknown key. */
internal fun tabTargetFor(key: String): PamDestination? = when (key) {
    PamDestination.TAB_OVERVIEW -> PamDestination.Overview()
    PamDestination.TAB_TRANSACTIONS -> PamDestination.Transactions()
    PamDestination.TAB_ANALYSIS -> PamDestination.Analysis()
    PamDestination.TAB_SETTINGS -> PamDestination.Settings
    else -> null
}

/**
 * True when the transactions route was opened from another screen with a filter (FR-32), so Back
 * must return there instead of the tab behaving like a root destination. A direction-only tap —
 * Overview "Masuk"/"Keluar" — is a drill-down for exactly that reason.
 */
internal fun PamDestination.Transactions.isDrillDown(): Boolean =
    monthId != null || categoryCode != null || dayIso != null || direction != null || bank != null

/** SavedStateHandle key for the one-shot "a manual row was saved in this month" navigation result. */
internal const val MANUAL_SAVE_MONTH_KEY = "manualSaveMonthId"

/**
 * FR-26 follow-up: hands the month of a freshly saved manual row to the screen underneath so its
 * list can reload page one. Without it the list only refreshed through [com.pam.recap.domain.repository.FinanceRefreshBus],
 * which is a plain in-memory event and is missed whenever the list was not collecting at that
 * instant (for example when it is rebuilt on the way back from the form).
 */
internal fun NavHostController.publishManualSaveMonth(monthId: String?) {
    previousBackStackEntry?.savedStateHandle?.set(MANUAL_SAVE_MONTH_KEY, monthId)
}
