package io.github.benjaminbiber.quitt.ui.navigation

import io.github.benjaminbiber.quitt.data.model.PersonId
import kotlinx.coroutines.flow.StateFlow

interface QuittNavigator {
    fun open(route: Route)

    fun back()

    /** Schließt den Personen-Picker und gibt die Auswahl an die aufrufende Seite. */
    fun finishPicking(ids: List<PersonId>)

    /** Ergebnis des Pickers, wird beim Lesen verbraucht. */
    val pickedPersons: StateFlow<List<PersonId>?>

    fun consumePickedPersons()
}
