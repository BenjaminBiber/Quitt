package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.ui.components.DateDialog
import io.github.benjaminbiber.quitt.ui.components.QuittChip
import io.github.benjaminbiber.quitt.ui.components.icon
import io.github.benjaminbiber.quitt.ui.components.label
import io.github.benjaminbiber.quitt.ui.format.recurrenceText
import io.github.benjaminbiber.quitt.ui.format.relativeDate
import java.util.Locale

/** Kategorien in einer Reihe zum Wischen. */
@Composable
internal fun CategoryChips(selected: Category?, onSelect: (Category) -> Unit) {
    ChipRow {
        Category.entries.forEach { category ->
            QuittChip(
                text = stringResource(category.label),
                selected = category == selected,
                onClick = { onSelect(category) },
                leading = { ChipIcon(category.icon, size = 20) },
            )
        }
    }
}

/**
 * Titel, Datum und „Wiederholen“, bei großer Schrift in mehreren Zeilen.
 * Antippen des Titels ruft [onEditTitle], das Textfeld dazu ist [TitleField].
 */
@Composable
internal fun DetailChips(state: EntryEditorState, actions: EntryEditorActions, onEditTitle: () -> Unit) {
    val draft = state.draft
    var pickDate by rememberSaveable { mutableStateOf(false) }
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuittChip(
            text = draft.title.trim().shortened().ifEmpty { stringResource(R.string.entry_name) },
            selected = draft.title.isNotBlank(),
            onClick = onEditTitle,
            leading = { ChipIcon(Icons.Rounded.Edit) },
        )
        QuittChip(
            text = relativeDate(draft.date, state.today).replaceFirstChar { it.titlecase(Locale.GERMANY) },
            selected = draft.date != state.today,
            onClick = { pickDate = true },
            leading = { ChipIcon(Icons.Rounded.CalendarToday) },
        )
        actions.onRepeat?.let { onRepeat ->
            val rhythm = draft.repeatInput?.recurrence
            QuittChip(
                text = if (rhythm == null) stringResource(R.string.entry_repeat) else recurrenceText(rhythm),
                selected = draft.repeat != null,
                onClick = onRepeat,
                leading = { ChipIcon(Icons.Rounded.Autorenew) },
            )
        }
    }
    if (pickDate) {
        DateDialog(
            date = draft.date,
            onDate = {
                pickDate = false
                actions.onChange { copy(date = it) }
            },
            onDismiss = { pickDate = false },
        )
    }
}

private const val MAX_CHIP_CHARS = 24

/** Damit das Datum neben einem langen Titel sichtbar bleibt. */
private fun String.shortened(): String =
    if (length <= MAX_CHIP_CHARS) this else take(MAX_CHIP_CHARS - 1).trimEnd() + "…"

@Composable
private fun ChipIcon(icon: ImageVector, size: Int = 18) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(size.dp))
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}
