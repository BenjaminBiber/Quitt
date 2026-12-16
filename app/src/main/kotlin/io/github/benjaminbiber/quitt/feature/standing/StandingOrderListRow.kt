package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.AmountText
import io.github.benjaminbiber.quitt.ui.components.DateTile
import io.github.benjaminbiber.quitt.ui.format.recurrenceText
import java.util.Locale

/** Deckkraft für pausierte und beendete Aufträge. */
private const val MUTED_ALPHA = 0.6f

/** Zeile: Kalenderblatt mit dem nächsten Termin, Titel, „Jonas, jeden Monat am 1.“, Betrag mit Vorzeichen. */
@Composable
internal fun StandingOrderListRow(item: StandingOrderItem, muted: Boolean, onClick: () -> Unit) {
    val rhythm = recurrenceText(item.order.recurrence).replaceFirstChar { it.lowercase(Locale.GERMANY) }
    // Wie in der Übersicht: Bei großer Schrift steht der Betrag unter dem Titel, sonst brechen Wörter.
    val stacked = LocalDensity.current.fontScale >= STACKED_FONT_SCALE
    val amount = @Composable {
        AmountText(
            amount = item.order.amount,
            signed = true,
            neutral = muted,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MaterialTheme.typography.headlineSmall.fontFamily,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .alpha(if (muted) MUTED_ALPHA else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DateTile(item.date)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(item.order.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (item.personName.isEmpty()) {
                    rhythm
                } else {
                    stringResource(R.string.standing_row_line, item.personName, rhythm)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (stacked) amount()
        }
        if (!stacked) amount()
    }
}

/** Ab dieser Schriftgröße steht der Betrag unter dem Titel. */
internal const val STACKED_FONT_SCALE = 1.5f
