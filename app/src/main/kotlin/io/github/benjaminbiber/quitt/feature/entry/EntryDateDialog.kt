package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Kalender zum Wählen des Buchungsdatums. Der `DatePicker` rechnet in UTC, unabhängig von der Zeitzone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryDateDialog(date: LocalDate, onDate: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = picker.selectedDateMillis != null,
                onClick = {
                    picker.selectedDateMillis?.let {
                        onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
            ) { Text(stringResource(R.string.entry_date_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.entry_date_cancel)) }
        },
    ) {
        DatePicker(state = picker)
    }
}
