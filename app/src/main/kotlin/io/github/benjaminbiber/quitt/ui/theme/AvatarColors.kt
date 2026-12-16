package io.github.benjaminbiber.quitt.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Hintergrund für die Initialen von [name], stabil über Neustarts hinweg: `String.hashCode` ist
 * in der Java-Spezifikation festgelegt. Die Schrift darauf ist immer [avatarInk].
 */
internal fun avatarBackground(name: String): Color =
    AvatarPalette[Math.floorMod(name.trim().hashCode(), AvatarPalette.size)]

/** Schrift auf [avatarBackground]. */
internal val avatarInk: Color get() = AvatarInk
