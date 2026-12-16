package io.github.benjaminbiber.quitt.feature.settings

import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.data.settings.ThemeMode

/** Was sich auf der Einstellungsseite antippen lässt. */
internal class SettingsActions(
    val onBack: () -> Unit = {},
    val onTheme: (ThemeMode) -> Unit = {},
    val onNumberPad: (NumberPad) -> Unit = {},
    val onLock: (Boolean) -> Unit = {},
    val onPayment: () -> Unit = {},
    val onBackup: () -> Unit = {},
    val onSource: () -> Unit = {},
    val onLicenses: () -> Unit = {},
    /** Nur im Debug-Build gesetzt: fünfmal antippen lädt Beispieldaten. */
    val onVersion: (() -> Unit)? = null,
)
