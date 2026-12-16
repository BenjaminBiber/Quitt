package io.github.benjaminbiber.quitt.feature.backup

import androidx.compose.runtime.Composable
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.navigation.PlaceholderPage
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Platzhalter, den das Feature-Ticket füllt. */
@Composable
fun BackupScreen(navigator: QuittNavigator) {
    PlaceholderPage(title = R.string.navigation_page_backup, onBack = navigator::back)
}
