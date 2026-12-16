package io.github.benjaminbiber.quitt.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Werte und Verwendung: docs/design.md. Farben außerhalb dieser Datei nie als Hex-Wert schreiben.
private val Quitte = Color(0xFFF6D33C)
private val QuitteTinte = Color(0xFF221C00)
private val QuitteDunkel = Color(0xFF6F5600)
private val Pflaume = Color(0xFF6747C7)
private val PflaumeHell = Color(0xFFB9A2FF)
private val PflaumeTinte = Color(0xFF1E1240)

/** Farben mit fachlicher Bedeutung, die das Material-Schema nicht kennt. */
@Immutable
data class BalanceColors(
    /** Fläche „du bekommst“ (Quitte) */
    val incoming: Color,
    val onIncoming: Color,
    /** Text „du bekommst“ auf normalem Hintergrund */
    val incomingText: Color,
    /** Fläche „du schuldest“ (Pflaume) */
    val outgoing: Color,
    val onOutgoing: Color,
    /** Text „du schuldest“ auf normalem Hintergrund */
    val outgoingText: Color,
    /** Blatt und Stiel der Früchte, Balken der Waage */
    val leaf: Color,
)

internal val DarkBalanceColors = BalanceColors(
    incoming = Quitte,
    onIncoming = QuitteTinte,
    incomingText = Quitte,
    outgoing = PflaumeHell,
    onOutgoing = PflaumeTinte,
    outgoingText = PflaumeHell,
    leaf = Color(0xFF7FA66A),
)

internal val LightBalanceColors = BalanceColors(
    incoming = Quitte,
    onIncoming = QuitteTinte,
    incomingText = QuitteDunkel,
    outgoing = Pflaume,
    onOutgoing = Color.White,
    outgoingText = Pflaume,
    leaf = Color(0xFF4C7A3A),
)

internal val LocalBalanceColors = staticCompositionLocalOf { DarkBalanceColors }

internal val DarkColors = darkColorScheme(
    primary = Quitte,
    onPrimary = QuitteTinte,
    primaryContainer = Color(0xFF3D3408),
    onPrimaryContainer = Color(0xFFFFE98A),
    secondary = PflaumeHell,
    onSecondary = PflaumeTinte,
    secondaryContainer = Color(0xFF34265F),
    onSecondaryContainer = Color(0xFFE6DDFF),
    tertiary = Color(0xFF7FA66A),
    onTertiary = Color(0xFF0E1F06),
    background = Color(0xFF111510),
    onBackground = Color(0xFFF0F3EB),
    surface = Color(0xFF111510),
    onSurface = Color(0xFFF0F3EB),
    surfaceVariant = Color(0xFF262C23),
    onSurfaceVariant = Color(0xFFABB4A2),
    surfaceContainerLowest = Color(0xFF0C0F0B),
    surfaceContainerLow = Color(0xFF171C15),
    surfaceContainer = Color(0xFF1B2119),
    surfaceContainerHigh = Color(0xFF242B21),
    surfaceContainerHighest = Color(0xFF2F372B),
    outline = Color(0xFF6C7664),
    outlineVariant = Color(0xFF363E31),
    error = Color(0xFFFFB4A6),
    onError = Color(0xFF5C1206),
)

internal val LightColors = lightColorScheme(
    primary = Quitte,
    onPrimary = QuitteTinte,
    primaryContainer = Color(0xFFFFEFA8),
    onPrimaryContainer = QuitteTinte,
    secondary = Pflaume,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9E0FF),
    onSecondaryContainer = PflaumeTinte,
    tertiary = Color(0xFF4C7A3A),
    onTertiary = Color.White,
    background = Color(0xFFF1F5EC),
    onBackground = Color(0xFF161A14),
    surface = Color(0xFFF1F5EC),
    onSurface = Color(0xFF161A14),
    surfaceVariant = Color(0xFFDFE6D7),
    onSurfaceVariant = Color(0xFF525C4A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFCF7),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE6ECDF),
    surfaceContainerHighest = Color(0xFFDCE3D4),
    outline = Color(0xFF7A8571),
    outlineVariant = Color(0xFFCBD4C1),
    error = Color(0xFFA8321C),
    onError = Color.White,
)
