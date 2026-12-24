package io.github.benjaminbiber.quitt.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseItemId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.feature.backup.BackupScreen
import io.github.benjaminbiber.quitt.feature.entry.EntryEditorScreen
import io.github.benjaminbiber.quitt.feature.insights.InsightsScreen
import io.github.benjaminbiber.quitt.feature.loan.LoanEditorScreen
import io.github.benjaminbiber.quitt.feature.overview.OverviewScreen
import io.github.benjaminbiber.quitt.feature.person.PersonDetailScreen
import io.github.benjaminbiber.quitt.feature.picker.PersonPickerScreen
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseDetailScreen
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseEditorScreen
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseItemEditorScreen
import io.github.benjaminbiber.quitt.feature.purchase.PurchasesScreen
import io.github.benjaminbiber.quitt.feature.remind.PaymentDetailsScreen
import io.github.benjaminbiber.quitt.feature.remind.RemindScreen
import io.github.benjaminbiber.quitt.feature.settings.SettingsScreen
import io.github.benjaminbiber.quitt.feature.settle.SettleScreen
import io.github.benjaminbiber.quitt.feature.standing.StandingOrderEditorScreen
import io.github.benjaminbiber.quitt.feature.standing.StandingOrdersScreen

/** Deep Links nur für explizite Intents der eigenen App (Benachrichtigung, Widget). */
const val DEEP_LINK_STANDING_ORDERS = "quitt://standing-orders"
const val DEEP_LINK_NEW_ENTRY = "quitt://entry/new"

private const val FADE_MILLIS = 150
private const val SLIDE_MILLIS = 300

@Composable
fun QuittNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = Route.Overview,
        modifier = modifier,
        enterTransition = { if (isTabSwitch()) fadeIn(tween(FADE_MILLIS)) else slide(SlideDirection.Start) },
        exitTransition = { if (isTabSwitch()) fadeOut(tween(FADE_MILLIS)) else slideOut(SlideDirection.Start) },
        popEnterTransition = { if (isTabSwitch()) fadeIn(tween(FADE_MILLIS)) else slide(SlideDirection.End) },
        popExitTransition = { if (isTabSwitch()) fadeOut(tween(FADE_MILLIS)) else slideOut(SlideDirection.End) },
    ) {
        composable<Route.Overview> { OverviewScreen(navigatorFor(navController, it)) }
        composable<Route.Purchases> { PurchasesScreen(navigatorFor(navController, it)) }
        composable<Route.StandingOrders>(
            deepLinks = listOf(navDeepLink<Route.StandingOrders>(basePath = DEEP_LINK_STANDING_ORDERS)),
        ) { StandingOrdersScreen(navigatorFor(navController, it)) }
        composable<Route.Insights> { InsightsScreen(navigatorFor(navController, it)) }

        composable<Route.PersonDetail> {
            val route = it.toRoute<Route.PersonDetail>()
            PersonDetailScreen(navigatorFor(navController, it), PersonId(route.personId))
        }
        composable<Route.EntryEditor>(
            deepLinks = listOf(navDeepLink<Route.EntryEditor>(basePath = DEEP_LINK_NEW_ENTRY)),
        ) {
            val route = it.toRoute<Route.EntryEditor>()
            EntryEditorScreen(
                navigator = navigatorFor(navController, it),
                personId = route.personId?.let(::PersonId),
                entryId = route.entryId?.let(::EntryId),
                purchaseId = route.purchaseId?.let(::PurchaseId),
            )
        }
        composable<Route.PurchaseEditor> {
            val route = it.toRoute<Route.PurchaseEditor>()
            PurchaseEditorScreen(navigatorFor(navController, it), route.purchaseId?.let(::PurchaseId))
        }
        composable<Route.PurchaseDetail> {
            val route = it.toRoute<Route.PurchaseDetail>()
            PurchaseDetailScreen(navigatorFor(navController, it), PurchaseId(route.purchaseId))
        }
        composable<Route.PurchaseItemEditor> {
            val route = it.toRoute<Route.PurchaseItemEditor>()
            PurchaseItemEditorScreen(
                navigator = navigatorFor(navController, it),
                purchaseId = PurchaseId(route.purchaseId),
                itemId = route.itemId?.let(::PurchaseItemId),
            )
        }
        composable<Route.StandingOrderEditor> {
            val route = it.toRoute<Route.StandingOrderEditor>()
            StandingOrderEditorScreen(
                navigator = navigatorFor(navController, it),
                orderId = route.orderId?.let(::StandingOrderId),
                personId = route.personId?.let(::PersonId),
            )
        }
        composable<Route.LoanEditor> {
            val route = it.toRoute<Route.LoanEditor>()
            LoanEditorScreen(
                navigator = navigatorFor(navController, it),
                personId = route.personId?.let(::PersonId),
                loanId = route.loanId?.let(::LoanId),
            )
        }
        composable<Route.PersonPicker> {
            PersonPickerScreen(navigatorFor(navController, it), it.toRoute<Route.PersonPicker>().multiple)
        }
        composable<Route.Settle> {
            SettleScreen(navigatorFor(navController, it), PersonId(it.toRoute<Route.Settle>().personId))
        }
        composable<Route.Remind> {
            RemindScreen(navigatorFor(navController, it), PersonId(it.toRoute<Route.Remind>().personId))
        }
        composable<Route.PaymentDetailsEditor> { PaymentDetailsScreen(navigatorFor(navController, it)) }
        composable<Route.SettingsPage> { SettingsScreen(navigatorFor(navController, it)) }
        composable<Route.BackupPage> { BackupScreen(navigatorFor(navController, it)) }
    }
}

@Composable
private fun navigatorFor(navController: NavController, entry: NavBackStackEntry): QuittNavigator =
    remember(entry) { NavControllerNavigator(navController, entry, entry.lifecycleScope) }

internal val NavDestination.isTab: Boolean
    get() = hasRoute(Route.Overview::class) ||
        hasRoute(Route.Purchases::class) ||
        hasRoute(Route.StandingOrders::class) ||
        hasRoute(Route.Insights::class)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.isTab && targetState.destination.isTab

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slide(direction: SlideDirection): EnterTransition =
    slideIntoContainer(direction, tween(SLIDE_MILLIS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideOut(direction: SlideDirection): ExitTransition =
    slideOutOfContainer(direction, tween(SLIDE_MILLIS))
