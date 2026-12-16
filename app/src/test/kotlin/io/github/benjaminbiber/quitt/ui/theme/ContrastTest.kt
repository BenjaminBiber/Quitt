package io.github.benjaminbiber.quitt.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/** Jedes Paar aus Schrift und Grund, das die App verwendet, hat mindestens 4,5 : 1 (docs/design.md). */
class ContrastTest {
    private fun pairs(scheme: ColorScheme, balance: BalanceColors): Map<String, Pair<Color, Color>> {
        val grounds = mapOf(
            "background" to scheme.background,
            "surface" to scheme.surface,
            "surfaceContainerLow" to scheme.surfaceContainerLow,
            "surfaceContainer" to scheme.surfaceContainer,
            "surfaceContainerHigh" to scheme.surfaceContainerHigh,
        )
        val texts = mapOf(
            "onSurface" to scheme.onSurface,
            "onSurfaceVariant" to scheme.onSurfaceVariant,
            "incomingText" to balance.incomingText,
            "outgoingText" to balance.outgoingText,
            "error" to scheme.error,
        )
        val onGrounds = texts.flatMap { (text, color) ->
            grounds.map { (ground, background) -> "$text auf $ground" to (color to background) }
        }
        return onGrounds.toMap() + mapOf(
            "onPrimary" to (scheme.onPrimary to scheme.primary),
            "onPrimaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
            "onSecondary" to (scheme.onSecondary to scheme.secondary),
            "onSecondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
            "onTertiary" to (scheme.onTertiary to scheme.tertiary),
            "onError" to (scheme.onError to scheme.error),
            "onErrorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "inverseOnSurface" to (scheme.inverseOnSurface to scheme.inverseSurface),
            "inversePrimary" to (scheme.inversePrimary to scheme.inverseSurface),
            "onIncoming" to (balance.onIncoming to balance.incoming),
            "onOutgoing" to (balance.onOutgoing to balance.outgoing),
        )
    }

    private fun check(scheme: ColorScheme, balance: BalanceColors) = pairs(scheme, balance).forEach { (name, pair) ->
        assertWithMessage(name).that(contrast(pair.first, pair.second)).isAtLeast(4.5f)
    }

    @Test
    fun `dunkel ist jeder Text lesbar`() = check(DarkColors, DarkBalanceColors)

    @Test
    fun `hell ist jeder Text lesbar`() = check(LightColors, LightBalanceColors)
}
