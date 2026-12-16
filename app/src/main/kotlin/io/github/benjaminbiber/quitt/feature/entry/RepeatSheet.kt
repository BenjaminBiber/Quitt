package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceInput
import io.github.benjaminbiber.quitt.feature.standing.RecurrencePicker
import io.github.benjaminbiber.quitt.feature.standing.RecurrencePreview
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * Blatt hinter dem Chip „Wiederholen“ (FR-34). Der Start ist das Datum der Buchung, deshalb fehlt er im
 * Picker. „Wiederholen“ übernimmt, „Nicht wiederholen“ nimmt eine Wiederholung wieder heraus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RepeatSheet(
    initial: RecurrenceInput,
    today: LocalDate,
    onApply: (RecurrenceInput) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val close: (() -> Unit) -> Unit = { action ->
        scope.launch { sheet.hide() }.invokeOnCompletion {
            action()
            onDismiss()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        RepeatSheetContent(
            initial = initial,
            today = today,
            onApply = { close { onApply(it) } },
            onRemove = { close(onRemove) },
        )
    }
}

@Composable
internal fun RepeatSheetContent(
    initial: RecurrenceInput,
    today: LocalDate,
    onApply: (RecurrenceInput) -> Unit,
    onRemove: () -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.standing_repeat_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.standing_repeat_starts),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RecurrencePicker(value = value, onChange = { value = it }, showStart = false)
        RecurrencePreview(upcoming = value.upcoming(today), pastDue = value.pastDue(today), asks = false)
        QuittButton(
            text = stringResource(R.string.standing_repeat_apply),
            onClick = { onApply(value) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
            enabled = value.recurrence != null,
        )
        QuittButton(
            text = stringResource(R.string.standing_repeat_remove),
            onClick = onRemove,
            modifier = Modifier.fillMaxWidth(),
            style = QuittButtonStyle.Secondary,
        )
    }
}
