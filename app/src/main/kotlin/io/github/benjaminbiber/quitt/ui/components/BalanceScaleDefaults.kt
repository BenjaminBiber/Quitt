package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

object BalanceScaleDefaults {
    /** Helle Waage auf dem normalen Hintergrund. */
    @Composable
    @ReadOnlyComposable
    fun colors(): BalanceScaleColors {
        val scheme = MaterialTheme.colorScheme
        val balance = MaterialTheme.balanceColors
        return BalanceScaleColors(
            frame = scheme.onSurface,
            hole = scheme.background,
            quince = balance.incoming,
            plum = balance.outgoing,
            furrow = balance.furrow,
            leaf = balance.leaf,
            stem = balance.stem,
        )
    }

    /** Dunkle Waage auf quittengelber Fläche, für den Bildschirm „Quitt!“. */
    @Composable
    @ReadOnlyComposable
    fun onIncomingColors(): BalanceScaleColors {
        val balance = MaterialTheme.balanceColors
        return BalanceScaleColors(
            frame = balance.onIncoming,
            hole = balance.incoming,
            quince = balance.incomingPale,
            plum = balance.outgoingStrong,
            furrow = balance.furrow,
            leaf = balance.leaf,
            stem = balance.stem,
        )
    }
}
