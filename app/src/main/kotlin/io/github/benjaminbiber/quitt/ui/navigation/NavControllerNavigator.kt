package io.github.benjaminbiber.quitt.ui.navigation

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import io.github.benjaminbiber.quitt.data.model.PersonId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Navigator für genau einen Eintrag des Back Stacks. Das Ergebnis des Pickers liegt im
 * `SavedStateHandle` dieses Eintrags und übersteht damit auch den Prozesstod.
 */
class NavControllerNavigator(
    private val navController: NavController,
    private val entry: NavBackStackEntry,
    scope: CoroutineScope,
) : QuittNavigator {
    override fun open(route: Route) {
        if (route.isTab) {
            navController.openTab(route)
        } else {
            navController.navigate(route)
        }
    }

    override fun back() {
        if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack()
    }

    override fun finishPicking(ids: List<PersonId>) {
        navController.previousBackStackEntry
            ?.savedStateHandle
            ?.set(PICKED_PERSONS_KEY, LongArray(ids.size) { ids[it].value })
        back()
    }

    override val pickedPersons: StateFlow<List<PersonId>?> =
        entry.savedStateHandle
            .getStateFlow<LongArray?>(PICKED_PERSONS_KEY, null)
            .map { it.toPersonIds() }
            .stateIn(
                scope,
                SharingStarted.Eagerly,
                entry.savedStateHandle.get<LongArray>(PICKED_PERSONS_KEY).toPersonIds(),
            )

    override fun consumePickedPersons() {
        entry.savedStateHandle[PICKED_PERSONS_KEY] = null
    }

    private companion object {
        const val PICKED_PERSONS_KEY = "quitt.pickedPersons"

        fun LongArray?.toPersonIds(): List<PersonId>? = this?.map(::PersonId)
    }
}

/** Reiterwechsel: Der Stapel des verlassenen Reiters wird gesichert und beim Zurückkehren wiederhergestellt. */
internal fun NavController.openTab(route: Route) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

internal val Route.isTab: Boolean
    get() = this == Route.Overview || this == Route.Purchases || this == Route.StandingOrders || this == Route.Insights
