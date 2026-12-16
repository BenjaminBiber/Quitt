package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.runtime.Composable
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.ui.navigation.PlaceholderPage
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Platzhalter, den das Feature-Ticket füllt. */
@Composable
fun StandingOrderEditorScreen(navigator: QuittNavigator, orderId: StandingOrderId?, personId: PersonId?) {
    PlaceholderPage(title = R.string.navigation_page_standing_order_editor, onBack = navigator::back)
}
