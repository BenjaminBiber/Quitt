package io.github.benjaminbiber.quitt.widget

import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Stand des Widgets aus Datenbank und Einstellungen; meldet sich nur, wenn sich Sichtbares ändert. */
class WidgetStateSource @Inject constructor(persons: PersonRepository, settings: SettingsRepository) {
    val states: Flow<WidgetState> =
        combine(persons.observeAll(), settings.settings) { balances, current ->
            WidgetState.of(balances, locked = current.appLock)
        }.distinctUntilChanged()
}
