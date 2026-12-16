package io.github.benjaminbiber.quitt.feature.settle

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Tag der Rückzahlung, höchstens heute. Der DatePicker rechnet in Millisekunden um Mitternacht UTC. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettleDateDialog(date: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val untilToday = remember(today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today.utcMillis()

            override fun isSelectableYear(year: Int) = year <= today.year
        }
    }
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = date.utcMillis(),
        selectableDates = untilToday,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { picker.selectedDateMillis?.let { onPick(it.utcDate()) } },
                enabled = picker.selectedDateMillis != null,
            ) { Text(stringResource(R.string.settle_date_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settle_date_cancel)) }
        },
    ) {
        DatePicker(state = picker)
    }
}

private fun LocalDate.utcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.utcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
