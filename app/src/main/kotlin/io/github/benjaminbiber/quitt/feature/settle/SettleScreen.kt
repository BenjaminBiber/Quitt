package io.github.benjaminbiber.quitt.feature.settle

import androidx.compose.runtime.Composable
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.navigation.PlaceholderPage
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Platzhalter, den das Feature-Ticket füllt. */
@Composable
fun SettleScreen(navigator: QuittNavigator, personId: PersonId) {
    PlaceholderPage(title = R.string.navigation_page_settle, onBack = navigator::back)
}
