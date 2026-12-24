package io.github.benjaminbiber.quitt.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.benjaminbiber.quitt.R

private class Tab(val route: Route, @StringRes val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab(Route.Overview, R.string.navigation_tab_overview, Icons.Rounded.Balance),
    Tab(Route.Purchases, R.string.navigation_tab_purchases, Icons.Rounded.ShoppingBag),
    Tab(Route.StandingOrders, R.string.navigation_tab_standing_orders, Icons.Rounded.Autorenew),
    Tab(Route.Insights, R.string.navigation_tab_insights, Icons.Rounded.BarChart),
)

/** App-Rahmen: Seiten mit unterer Leiste, die nur auf den vier Reitern sichtbar ist. */
@Composable
fun QuittApp(modifier: Modifier = Modifier, navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (destination?.isTab == true) QuittBottomBar(destination, navController)
        },
    ) { insets ->
        QuittNavHost(
            navController = navController,
            modifier = Modifier
                .padding(insets)
                .consumeWindowInsets(insets),
        )
    }
}

@Composable
private fun QuittBottomBar(destination: NavDestination, navController: NavHostController) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = destination.hasRoute(tab.route::class),
                onClick = { navController.openTab(tab.route) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { TabLabel(stringResource(tab.label)) },
                colors = tabColors(),
            )
        }
    }
}

/** „Anschaffungen“ passt nur bis 110 % Schrift in ein Viertel der Breite, darüber wächst die Leiste nicht mit. */
@Composable
private fun TabLabel(text: String) {
    val density = LocalDensity.current
    val capped = Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_FONT_SCALE))
    CompositionLocalProvider(LocalDensity provides capped) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private const val MAX_LABEL_FONT_SCALE = 1.1f

/** Aktiver Reiter in Textfarbe. Die Voreinstellung wäre Pflaume, und die heißt in Quitt „du schuldest“. */
@Composable
private fun tabColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onSurface,
    selectedTextColor = MaterialTheme.colorScheme.onSurface,
    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)
