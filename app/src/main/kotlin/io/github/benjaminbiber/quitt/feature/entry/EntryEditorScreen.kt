package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.runtime.Composable
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.navigation.PlaceholderPage
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Platzhalter, den das Feature-Ticket füllt. */
@Composable
fun EntryEditorScreen(navigator: QuittNavigator, personId: PersonId?, entryId: EntryId?) {
    PlaceholderPage(title = R.string.navigation_page_entry_editor, onBack = navigator::back)
}
