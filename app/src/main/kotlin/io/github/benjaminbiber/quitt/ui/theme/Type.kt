package io.github.benjaminbiber.quitt.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.benjaminbiber.quitt.R

/** Für Beträge und große Titel, wie auf einem Preisschild am Marktstand. */
internal val Fraunces = FontFamily(
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    Font(R.font.fraunces_bold, FontWeight.Bold),
)

/** Für alles andere. */
internal val SourceSans = FontFamily(
    Font(R.font.source_sans_regular, FontWeight.Normal),
    Font(R.font.source_sans_semibold, FontWeight.SemiBold),
    Font(R.font.source_sans_bold, FontWeight.Bold),
)

private fun display(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Bold) = TextStyle(
    fontFamily = Fraunces,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = (-0.01 * size).sp,
)

private fun text(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = SourceSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    // Gleich breite Ziffern, damit Beträge in Listen untereinander stehen.
    fontFeatureSettings = "tnum",
)

internal val QuittTypography = Typography(
    displayLarge = display(56, 60),
    displayMedium = display(44, 48),
    displaySmall = display(34, 40),
    headlineLarge = display(30, 36),
    headlineMedium = display(26, 32),
    headlineSmall = display(22, 28, FontWeight.SemiBold),
    titleLarge = text(20, 26, FontWeight.Bold),
    titleMedium = text(17, 24, FontWeight.SemiBold),
    titleSmall = text(15, 20, FontWeight.SemiBold),
    bodyLarge = text(17, 24),
    bodyMedium = text(15, 21),
    bodySmall = text(13, 18),
    labelLarge = text(16, 20, FontWeight.SemiBold),
    labelMedium = text(13, 18, FontWeight.SemiBold),
    labelSmall = text(12, 16, FontWeight.SemiBold),
)
