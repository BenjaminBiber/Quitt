package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.ui.components.AmountText
import io.github.benjaminbiber.quitt.ui.components.icon
import io.github.benjaminbiber.quitt.ui.components.rowAmountStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Buchung im Verlauf: Icon, Titel, Datum mit Zusatz und Betrag mit Vorzeichen. Wischen nach links löscht,
 * für TalkBack gibt es dieselbe Aktion. [onClick] ist `null` bei Rückzahlungen, die sich nur löschen lassen.
 */
@Composable
internal fun EntryRow(
    entry: Entry,
    today: LocalDate,
    onClick: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val deleteLabel = stringResource(R.string.person_delete_entry)
    val state = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) onDelete() },
        backgroundContent = { DeleteBackground() },
    ) {
        // Aktion und Text in einem Knoten, sonst bietet TalkBack „Löschen“ auf einer stummen Fläche an.
        EntryContent(
            entry = entry,
            today = today,
            onClick = onClick,
            modifier = Modifier.semantics(mergeDescendants = true) {
                customActions = listOf(
                    CustomAccessibilityAction(deleteLabel) {
                        onDelete()
                        true
                    },
                )
            },
        )
    }
}

@Composable
private fun DeleteBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun EntryContent(entry: Entry, today: LocalDate, onClick: (() -> Unit)?, modifier: Modifier) {
    val repayment = entry.kind == EntryKind.REPAYMENT
    val icon = when {
        repayment -> Icons.Rounded.Check
        entry.standingOrderId != null -> Icons.Rounded.Autorenew
        else -> entry.category.icon
    }
    val extra = when {
        entry.split != null -> stringResource(R.string.person_entry_split, entry.split.partyCount)
        entry.standingOrderId != null -> stringResource(R.string.person_entry_standing)
        else -> null
    }
    val date = entryDate(entry.date, today)
    val line = if (extra == null) date else stringResource(R.string.person_entry_line, date, extra)
    val large = isLargeFont()
    val amount = @Composable {
        AmountText(
            amount = entry.amount,
            signed = true,
            neutral = repayment,
            style = rowAmountStyle(),
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Ab 150 % Schrift steht der Betrag unter dem Text.
            if (large) amount()
        }
        if (!large) amount()
    }
}

/** „Sa., 12. Dez.“, in einem anderen Jahr „Sa., 12. Dez. 2025“. */
internal fun entryDate(date: LocalDate, today: LocalDate, locale: Locale = Locale.GERMANY): String {
    val pattern = if (date.year == today.year) "EEE, d. MMM" else "EEE, d. MMM yyyy"
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}
