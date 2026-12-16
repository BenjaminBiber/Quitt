package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import io.github.benjaminbiber.quitt.ui.format.recurrenceText
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Ruhige Zeile für einen Dauerauftrag: „Handyvertrag, 12,00 €“ und „Jeden Monat am 15., nächstes Mal in 30 Tagen“. */
@Composable
internal fun StandingOrderRow(
    order: StandingOrder,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rhythm = recurrenceText(order.recurrence)
    val next = nextOccurrence(order, today)
    val line = when {
        order.paused -> stringResource(R.string.person_order_paused, rhythm)
        next == null -> rhythm
        else -> stringResource(
            R.string.person_order_line,
            rhythm,
            nextText(ChronoUnit.DAYS.between(today, next).toInt()),
        )
    }
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(24.dp))
            Column(Modifier.padding(start = 14.dp)) {
                Text(
                    text = stringResource(R.string.person_order_title, order.title, order.amount.abs().format()),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun nextText(days: Int): String = when (days) {
    0 -> stringResource(R.string.person_next_today)
    1 -> stringResource(R.string.person_next_tomorrow)
    else -> pluralStringResource(R.plurals.person_next_in_days, days, days)
}

/** Nächster offener Termin ab heute; `null`, wenn der Dauerauftrag ausgelaufen ist. */
internal fun nextOccurrence(order: StandingOrder, today: LocalDate): LocalDate? {
    val yesterday = today.minusDays(1)
    val after = order.processedUntil?.let { maxOf(it, yesterday) } ?: yesterday
    return order.recurrence.nextAfter(after)
}
