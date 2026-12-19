package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.theme.balanceColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Kalender zum Wählen eines Tages, mit [earliest] frühestens und mit [latest] höchstens bis dahin. Der `DatePicker`
 * rechnet in Millisekunden um Mitternacht UTC, unabhängig von der Zeitzone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(
    date: LocalDate,
    onDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    latest: LocalDate? = null,
    earliest: LocalDate? = null,
) {
    val selectable = remember(earliest, latest) { DateRange(earliest, latest) }
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = date.utcMillis(),
        selectableDates = selectable,
    )
    val colors = DatePickerDefaults.colors(
        todayContentColor = MaterialTheme.balanceColors.incomingText,
        todayDateBorderColor = MaterialTheme.balanceColors.incomingText,
        currentYearContentColor = MaterialTheme.balanceColors.incomingText,
        dateTextFieldColors = quittFieldColors(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            DialogButton(
                text = stringResource(R.string.components_date_ok),
                onClick = { picker.selectedDateMillis?.let { onDate(it.utcDate()) } },
                enabled = picker.selectedDateMillis != null,
            )
        },
        dismissButton = { DialogButton(stringResource(R.string.components_date_cancel), onDismiss) },
        colors = colors,
    ) {
        DatePicker(state = picker, colors = colors)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private class DateRange(private val earliest: LocalDate?, private val latest: LocalDate?) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = (earliest == null || utcTimeMillis >= earliest.utcMillis()) &&
        (latest == null || utcTimeMillis <= latest.utcMillis())

    override fun isSelectableYear(year: Int) =
        (earliest == null || year >= earliest.year) && (latest == null || year <= latest.year)
}

private fun LocalDate.utcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.utcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
