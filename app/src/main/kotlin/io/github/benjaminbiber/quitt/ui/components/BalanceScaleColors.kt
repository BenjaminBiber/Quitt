package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Farben der Waage. Vorgaben in [BalanceScaleDefaults]. */
@Immutable
data class BalanceScaleColors(
    /** Balken, Drehpunkt, Schalen; die Fäden in derselben Farbe halb durchsichtig */
    val frame: Color,
    /** Loch im Drehpunkt, gleich dem Hintergrund hinter der Waage */
    val hole: Color,
    val quince: Color,
    val plum: Color,
    val furrow: Color,
    val leaf: Color,
    val stem: Color,
)
