package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.benjaminbiber.quitt.data.settings.NumberPad

/** Die Wahl aus den Einstellungen; gesetzt in `MainActivity`. */
val LocalNumberPad = staticCompositionLocalOf { NumberPad.QUITT }
