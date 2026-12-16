package io.github.benjaminbiber.quitt.feature.entry

import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route
import kotlinx.coroutines.flow.MutableStateFlow

/** Merkt sich, was der Editor öffnet, und liefert eine vorgegebene Auswahl. */
internal class FakeNavigator : QuittNavigator {
    val opened = mutableListOf<Route>()
    var backs = 0
    override val pickedPersons = MutableStateFlow<List<PersonId>?>(null)

    override fun open(route: Route) {
        opened += route
    }

    override fun back() {
        backs++
    }

    override fun finishPicking(ids: List<PersonId>) = Unit

    override fun consumePickedPersons() {
        pickedPersons.value = null
    }
}
