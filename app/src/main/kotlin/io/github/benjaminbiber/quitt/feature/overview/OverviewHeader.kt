package io.github.benjaminbiber.quitt.feature.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.components.AmountText
import io.github.benjaminbiber.quitt.ui.components.BalanceScale
import io.github.benjaminbiber.quitt.ui.components.RollingAmount

/** Überschrift nach Vorzeichen, Gesamtbetrag ohne Vorzeichen, Waage und die Teilsummen unter den Schalen. */
@Composable
internal fun OverviewHeader(total: Money, incoming: Money, outgoing: Money) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val headline = when {
            total.isPositive -> R.string.overview_headline_positive
            total.isNegative -> R.string.overview_headline_negative
            else -> R.string.overview_headline_zero
        }
        Text(
            text = stringResource(headline),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RollingAmount(total, modifier = Modifier.fillMaxWidth())
        BalanceScale(
            incoming = incoming,
            outgoing = outgoing,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            Subtotal(incoming, R.string.components_incoming)
            Subtotal(-outgoing, R.string.components_outgoing)
        }
    }
}

@Composable
private fun Subtotal(amount: Money, label: Int) {
    // Betrag und Wort gehören zusammen, TalkBack liest sie in einem Zug.
    Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        AmountText(amount, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
