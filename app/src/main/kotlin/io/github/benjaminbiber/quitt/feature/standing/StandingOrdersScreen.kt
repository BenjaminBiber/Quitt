package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.runtime.Composable
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.navigation.PlaceholderPage
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Platzhalter, den das Feature-Ticket füllt. */
@Composable
fun StandingOrdersScreen(navigator: QuittNavigator) {
    PlaceholderPage(title = R.string.navigation_tab_standing_orders, onBack = null)
}
