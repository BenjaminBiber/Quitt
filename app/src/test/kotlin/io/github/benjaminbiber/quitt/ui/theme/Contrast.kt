package io.github.benjaminbiber.quitt.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

/** Kontrastverhältnis nach WCAG; durchscheinende Schrift wird vorher auf ihren Grund gelegt. */
internal fun contrast(text: Color, background: Color): Float {
    val shown = text.compositeOver(background).luminance()
    val light = maxOf(shown, background.luminance())
    val dark = minOf(shown, background.luminance())
    return (light + 0.05f) / (dark + 0.05f)
}
