package io.github.benjaminbiber.quitt.feature.insights

import androidx.compose.runtime.Composable
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.navigation.PlaceholderPage
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Platzhalter, den das Feature-Ticket füllt. */
@Composable
fun InsightsScreen(navigator: QuittNavigator) {
    PlaceholderPage(title = R.string.navigation_tab_insights, onBack = null)
}
