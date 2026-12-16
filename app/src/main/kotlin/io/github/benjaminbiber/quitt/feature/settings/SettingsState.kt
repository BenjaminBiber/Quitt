package io.github.benjaminbiber.quitt.feature.settings

import io.github.benjaminbiber.quitt.data.settings.Settings
import io.github.benjaminbiber.quitt.lock.AuthAvailability

data class SettingsState(val settings: Settings, val lockAvailability: AuthAvailability) {
    /** Ausschalten geht immer, Einschalten nur mit einer Gerätesperre. */
    val lockSwitchEnabled: Boolean get() = settings.appLock || lockAvailability == AuthAvailability.Available
}
