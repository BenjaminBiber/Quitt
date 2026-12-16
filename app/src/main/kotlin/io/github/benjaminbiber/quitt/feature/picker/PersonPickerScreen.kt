package io.github.benjaminbiber.quitt.feature.picker

import androidx.compose.runtime.Composable
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.navigation.PlaceholderPage
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Platzhalter, den das Feature-Ticket füllt. */
@Composable
fun PersonPickerScreen(navigator: QuittNavigator, multiple: Boolean) {
    PlaceholderPage(title = R.string.navigation_page_person_picker, onBack = navigator::back)
}
