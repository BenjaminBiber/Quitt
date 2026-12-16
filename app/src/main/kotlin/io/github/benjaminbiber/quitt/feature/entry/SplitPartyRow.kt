package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.components.PersonAvatar
import io.github.benjaminbiber.quitt.ui.components.quittFieldColors
import io.github.benjaminbiber.quitt.ui.components.spokenAmount

/** Zeile je Beteiligtem: gleich mit ihrem Teil, sonst mit Zähler oder Betragsfeld. */
@Composable
internal fun SplitPartyRow(party: Party, state: EntryEditorState, onChange: (EntryDraft.() -> EntryDraft) -> Unit) {
    val draft = state.draft
    val person = (party as? Party.Other)?.let { other -> state.selected.firstOrNull { it.id == other.id } }
    val name = if (party == Party.Me) {
        stringResource(R.string.entry_sheet_me)
    } else {
        person?.let { state.shortName(it.id) }.orEmpty()
    }
    val kind = if (draft.isShared) draft.splitKind else SplitKind.EQUAL
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PersonAvatar(person?.name ?: name, person?.photoUri, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (kind == SplitKind.SHARES) PartAmount(draft.partOf(party), MaterialTheme.typography.bodyMedium)
        }
        when (kind) {
            SplitKind.EQUAL -> PartAmount(draft.partOf(party), MaterialTheme.typography.titleMedium)
            SplitKind.SHARES ->
                ShareStepper(name, draft.sharesOf(party), onCount = { onChange { withShares(party, it) } })
            SplitKind.EXACT ->
                ExactField(name, draft.exactOf(party).digits, onText = { onChange { withExact(party, it) } })
        }
    }
}

@Composable
private fun PartAmount(part: Money?, style: TextStyle) {
    if (part == null) return
    val spoken = spokenAmount(part, signed = false)
    Text(
        text = part.format(),
        style = style,
        maxLines = 1,
        modifier = Modifier.semantics { contentDescription = spoken },
    )
}

@Composable
private fun ShareStepper(name: String, count: Int, onCount: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onCount(count - 1) }, enabled = count > 0) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.entry_sheet_less, name))
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 24.dp),
        )
        IconButton(onClick = { onCount(count + 1) }, enabled = count < EntryDraft.MAX_SHARES) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.entry_sheet_more, name))
        }
    }
}

@Composable
private fun ExactField(name: String, digits: String, onText: (String) -> Unit) {
    val description = stringResource(R.string.entry_sheet_amount_for, name)
    val style = MaterialTheme.typography.titleMedium
    // Wächst mit der Schriftgröße, damit „999999,99 €“ hineinpasst.
    val width = with(LocalDensity.current) { (style.fontSize * FIELD_WIDTH_EM).toDp() } + 32.dp
    OutlinedTextField(
        value = digits,
        onValueChange = onText,
        modifier = Modifier.width(width).semantics { contentDescription = description },
        textStyle = style.copy(textAlign = TextAlign.End),
        placeholder = {
            Text("0", style = style, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
        },
        suffix = { Text(stringResource(R.string.entry_currency), modifier = Modifier.padding(start = 4.dp)) },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        colors = quittFieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    )
}

private const val FIELD_WIDTH_EM = 6.5f
