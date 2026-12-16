package io.github.benjaminbiber.quitt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

private val QuittShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun QuittTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalBalanceColors provides if (darkTheme) DarkBalanceColors else LightBalanceColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = QuittTypography,
            shapes = QuittShapes,
            content = content,
        )
    }
}

/** Farben für „du bekommst“ und „du schuldest“, passend zum aktuellen Theme. */
val MaterialTheme.balanceColors: BalanceColors
    @Composable
    @ReadOnlyComposable
    get() = LocalBalanceColors.current
