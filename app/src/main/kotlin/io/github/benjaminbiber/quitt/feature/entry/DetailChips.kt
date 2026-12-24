package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.feature.person.isLargeFont
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceInput
import io.github.benjaminbiber.quitt.ui.components.DateDialog
import io.github.benjaminbiber.quitt.ui.format.recurrenceText
import io.github.benjaminbiber.quitt.ui.format.relativeDate
import io.github.benjaminbiber.quitt.ui.theme.balanceColors
import java.time.LocalDate
import java.util.Locale

/**
 * Titel, Datum und „Wiederholen“, je ein Drittel breit, bei großer Schrift untereinander.
 * Bewusst ohne Fläche, damit sie sich von den Kategorien abheben.
 * Antippen des Titels ruft [onEditTitle], das Textfeld dazu ist [TitleField]. Ohne [onRepeat] fehlt „Wiederholen“.
 */
@Composable
internal fun DetailChips(
    title: String,
    date: LocalDate,
    today: LocalDate,
    onEditTitle: () -> Unit,
    onDate: (LocalDate) -> Unit,
    repeat: RecurrenceInput? = null,
    onRepeat: (() -> Unit)? = null,
) {
    var pickDate by rememberSaveable { mutableStateOf(false) }
    DetailRow { modifier ->
        DetailButton(
            text = title.trim().ifEmpty { stringResource(R.string.entry_name) },
            selected = title.isNotBlank(),
            onClick = onEditTitle,
            icon = Icons.Rounded.Edit,
            modifier = modifier,
        )
        DetailButton(
            text = relativeDate(date, today).replaceFirstChar { it.titlecase(Locale.GERMANY) },
            selected = date != today,
            onClick = { pickDate = true },
            icon = Icons.Rounded.CalendarToday,
            modifier = modifier,
        )
        if (onRepeat != null) {
            val rhythm = repeat?.recurrence
            DetailButton(
                text = if (rhythm == null) stringResource(R.string.entry_repeat) else recurrenceText(rhythm),
                selected = repeat != null,
                onClick = onRepeat,
                icon = Icons.Rounded.Autorenew,
                modifier = modifier,
            )
        }
    }
    if (pickDate) {
        DateDialog(
            date = date,
            onDate = {
                pickDate = false
                onDate(it)
            },
            onDismiss = { pickDate = false },
        )
    }
}

@Composable
private fun DetailRow(content: @Composable (Modifier) -> Unit) {
    val outer = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
    if (isLargeFont()) {
        Column(outer) { content(Modifier.fillMaxWidth()) }
    } else {
        Row(outer, horizontalArrangement = Arrangement.spacedBy(8.dp)) { content(Modifier.weight(1f)) }
    }
}

@Composable
private fun DetailButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = Color.Transparent,
        contentColor = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (selected) MaterialTheme.balanceColors.incomingText else scheme.onSurfaceVariant,
            )
            // Ein Rhythmus wie „Jeden Monat am 16.“ braucht zwei Zeilen.
            Text(
                text = text,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
