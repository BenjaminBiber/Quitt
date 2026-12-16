package io.github.benjaminbiber.quitt.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Hintergrund für die Initialen von [name], stabil über Neustarts hinweg: `String.hashCode` ist
 * in der Java-Spezifikation festgelegt. Die Schrift darauf ist immer [avatarInk].
 */
internal fun avatarBackground(name: String): Color =
    AvatarPalette[Math.floorMod(mixed(name.trim().hashCode()), AvatarPalette.size)]

/**
 * Ganzzahl-Streuung nach Thomas Wang. Ohne sie zählen für die acht Farben nur die untersten drei Bits des
 * Hashwerts, und kurze Listen von Namen landen oft auf derselben Farbe.
 */
private fun mixed(hash: Int): Int {
    var h = (hash xor 61) xor (hash ushr 16)
    h *= 9
    h = h xor (h ushr 4)
    h *= 0x27d4eb2d
    return h xor (h ushr 15)
}

/** Schrift auf [avatarBackground]. */
internal val avatarInk: Color get() = AvatarInk
