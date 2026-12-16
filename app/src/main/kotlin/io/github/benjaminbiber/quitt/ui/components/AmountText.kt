package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

/**
 * Betrag in Fraunces, gefärbt nach Vorzeichen: positiv in Quittengelb (du bekommst), negativ in Pflaume
 * (du schuldest). Ohne [signed] steht der Betrag ohne Vorzeichen, die Richtung nennt dann ein Wort daneben;
 * mit [signed] „+ 12,50 €“ bzw. „− 12,50 €“. [neutral] färbt in `onSurfaceVariant`, etwa für Rückzahlungen.
 */
@Composable
fun AmountText(
    amount: Money,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineSmall,
    signed: Boolean = false,
    neutral: Boolean = false,
) {
    val color = when {
        neutral || amount.isZero -> MaterialTheme.colorScheme.onSurfaceVariant
        amount.isPositive -> MaterialTheme.balanceColors.incomingText
        else -> MaterialTheme.balanceColors.outgoingText
    }
    AmountText(amount, color, modifier, style, signed)
}

@Composable
private fun AmountText(amount: Money, color: Color, modifier: Modifier, style: TextStyle, signed: Boolean) {
    val spoken = spokenAmount(amount, signed)
    Text(
        text = amount.displayText(signed),
        modifier = modifier.semantics { contentDescription = spoken },
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
    )
}

@Preview
@Composable
private fun AmountTextPreview() {
    QuittTheme(darkTheme = true) {
        Column {
            AmountText(Money.of(96, 40))
            AmountText(Money.of(-39, 50))
            AmountText(Money.of(62, 40), signed = true)
            AmountText(Money.of(-20), signed = true, neutral = true)
        }
    }
}
