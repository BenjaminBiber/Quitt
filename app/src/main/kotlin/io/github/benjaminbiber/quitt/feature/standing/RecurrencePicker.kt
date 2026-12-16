package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.feature.entry.EntryDateDialog
import io.github.benjaminbiber.quitt.ui.components.QuittChip
import io.github.benjaminbiber.quitt.ui.components.SegmentedChoice
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Rhythmus wählen (FR-30): Woche, Monat oder Jahr, dazu „alle n“, Startdatum und Ende. Ohne [showStart]
 * fehlt das Startdatum, etwa beim Anschreiben, wo das Datum der Buchung der Start ist.
 */
@Composable
fun RecurrencePicker(
    value: RecurrenceInput,
    onChange: (RecurrenceInput) -> Unit,
    modifier: Modifier = Modifier,
    showStart: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SegmentedChoice(
            options = listOf(
                stringResource(R.string.standing_frequency_weekly),
                stringResource(R.string.standing_frequency_monthly),
                stringResource(R.string.standing_frequency_yearly),
            ),
            selected = value.frequency.ordinal,
            onSelect = { onChange(value.copy(frequency = Frequency.entries[it])) },
        )
        IntervalChoice(value, onChange)
        if (showStart) {
            LabeledRow(stringResource(R.string.standing_start)) {
                DateChip(value.start, onDate = { onChange(value.copy(start = it)) })
            }
        }
        Text(stringResource(R.string.standing_end), style = MaterialTheme.typography.titleSmall)
        SegmentedChoice(
            options = listOf(
                stringResource(R.string.standing_end_never),
                stringResource(R.string.standing_end_on),
                stringResource(R.string.standing_end_after),
            ),
            selected = value.end.ordinal,
            onSelect = { onChange(value.copy(end = RecurrenceEndKind.entries[it])) },
        )
        when (value.end) {
            RecurrenceEndKind.NEVER -> Unit
            RecurrenceEndKind.ON -> LabeledRow(stringResource(R.string.standing_end_on_date)) {
                DateChip(value.endDate, onDate = { onChange(value.copy(endDate = it)) })
            }
            RecurrenceEndKind.AFTER -> CountStepper(value.endCount) { onChange(value.withEndCount(it)) }
        }
    }
}

/** „Nächste Termine: 31. Januar, 28. Februar, 31. März“, darunter, wie viele vergangene sofort fällig werden. */
@Composable
fun RecurrencePreview(upcoming: List<LocalDate>, pastDue: Int, asks: Boolean, modifier: Modifier = Modifier) {
    val format = remember { DateTimeFormatter.ofPattern("d. MMMM", Locale.GERMANY) }
    Column(modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(
            text = if (upcoming.isEmpty()) {
                stringResource(R.string.standing_preview_none)
            } else {
                stringResource(R.string.standing_preview, upcoming.joinToString { it.format(format) })
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (pastDue > 0) {
            Text(
                text = pluralStringResource(
                    if (asks) R.plurals.standing_past_ask else R.plurals.standing_past_book,
                    pastDue,
                    pastDue,
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun IntervalChoice(value: RecurrenceInput, onChange: (RecurrenceInput) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(R.string.standing_interval_change)
    Box {
        QuittChip(
            text = intervalText(value.frequency, value.interval),
            selected = value.interval > 1,
            onClick = { open = true },
            leading = { Icon(Icons.Rounded.ExpandMore, contentDescription = description, Modifier.size(20.dp)) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (1..RecurrenceInput.MAX_INTERVAL).forEach { n ->
                DropdownMenuItem(
                    text = { Text(intervalText(value.frequency, n)) },
                    onClick = {
                        open = false
                        onChange(value.withInterval(n))
                    },
                )
            }
        }
    }
}

@Composable
private fun intervalText(frequency: Frequency, n: Int): String = pluralStringResource(
    when (frequency) {
        Frequency.WEEKLY -> R.plurals.standing_interval_weeks
        Frequency.MONTHLY -> R.plurals.standing_interval_months
        Frequency.YEARLY -> R.plurals.standing_interval_years
    },
    n,
    n,
)

@Composable
private fun LabeledRow(label: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
        content()
    }
}

@Composable
private fun DateChip(date: LocalDate, onDate: (LocalDate) -> Unit) {
    var pick by rememberSaveable { mutableStateOf(false) }
    val format = remember { DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMANY) }
    QuittChip(
        text = date.format(format),
        selected = true,
        onClick = { pick = true },
        leading = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, Modifier.size(18.dp)) },
    )
    if (pick) {
        EntryDateDialog(
            date = date,
            onDate = {
                pick = false
                onDate(it)
            },
            onDismiss = { pick = false },
        )
    }
}

/** „−  12 Mal  +“ */
@Composable
private fun CountStepper(count: Int, onCount: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onCount(count - 1) }, enabled = count > 1) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.standing_end_count_less))
        }
        Text(
            text = pluralStringResource(R.plurals.standing_end_count, count, count),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 72.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        IconButton(onClick = { onCount(count + 1) }, enabled = count < RecurrenceInput.MAX_COUNT) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.standing_end_count_more))
        }
    }
}
