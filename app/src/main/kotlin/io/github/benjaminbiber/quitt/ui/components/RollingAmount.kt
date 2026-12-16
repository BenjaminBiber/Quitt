package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme

/**
 * Großer Betrag ohne Vorzeichen, dessen Ziffern bei jeder Änderung einzeln rollen (450 ms). Alle Ziffern
 * sind so breit wie die breiteste, damit nichts springt. Passt der Betrag nicht in die Breite, wird die
 * Schrift kleiner statt umzubrechen.
 */
@Composable
fun RollingAmount(
    amount: Money,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val text = amount.displayText(signed = false)
    val spoken = spokenAmount(amount, signed = false)
    val animate = rememberAnimationsEnabled()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        fun digitWidth(style: TextStyle) = DIGITS.maxOf { measurer.measure(it.toString(), style).size.width }
        fun width(style: TextStyle): Int {
            val digit = digitWidth(style)
            return text.sumOf { if (it.isDigit()) digit else measurer.measure(it.toString(), style).size.width }
        }
        val fitted = remember(text, style, constraints.maxWidth, density) {
            val natural = width(style)
            if (!constraints.hasBoundedWidth || natural <= constraints.maxWidth) {
                style
            } else {
                val factor = constraints.maxWidth.toFloat() / natural
                style.copy(fontSize = style.fontSize * factor, letterSpacing = style.letterSpacing * factor)
            }
        }
        val digitWidth = remember(fitted, density) { with(density) { digitWidth(fitted).toDp() } }
        Row {
            text.forEachIndexed { index, char ->
                // Schlüssel von hinten: Die Cent bleiben dieselben Zellen, wenn vorn eine Stelle dazukommt.
                key(text.length - index) {
                    if (char.isDigit()) {
                        AnimatedContent(
                            targetState = char,
                            modifier = Modifier.width(digitWidth).clipToBounds(),
                            transitionSpec = { roll(initialState, targetState, animate) },
                            contentAlignment = Alignment.Center,
                            label = "digit",
                        ) { digit ->
                            Text(
                                text = digit.toString(),
                                style = fitted,
                                color = color,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.width(digitWidth),
                            )
                        }
                    } else {
                        Text(text = char.toString(), style = fitted, color = color, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

private const val ROLL_MILLIS = 450
private val DIGITS = '0'..'9'

/** Größere Ziffer rollt von unten herein, kleinere von oben. */
private fun roll(from: Char, to: Char, animate: Boolean): ContentTransform {
    if (!animate) return ContentTransform(EnterTransition.None, ExitTransition.None)
    val up = to > from
    val enter = slideInVertically(tween(ROLL_MILLIS)) { if (up) it else -it } + fadeIn(tween(ROLL_MILLIS))
    val exit = slideOutVertically(tween(ROLL_MILLIS)) { if (up) -it else it } + fadeOut(tween(ROLL_MILLIS))
    return ContentTransform(enter, exit, sizeTransform = SizeTransform(clip = true))
}

@Preview
@Composable
private fun RollingAmountPreview() {
    QuittTheme(darkTheme = true) {
        RollingAmount(Money.of(148, 20))
    }
}
