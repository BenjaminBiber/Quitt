package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.ui.components.AmountKeyboard
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.components.spokenAmount

private const val NBSP = ' '

/** Der Betrag beim Tippen, groß, darunter die Aufteilung zum Antippen. Beim Ändern steht dort die Richtung. */
@Composable
internal fun AmountHeader(
    state: EntryEditorState,
    onAmount: (AmountInput) -> Unit,
    onSplit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Beim Aufteilen einer Anschaffung steht der Betrag fest.
        if (state.distributing) TypedAmount(state.draft.amount) else AmountInputField(state.draft.amount, onAmount)
        if (state.editing) EditSummary(state) else SplitLine(state, onSplit)
    }
}

/** Großer Betrag, getippt mit dem Ziffernblock der Seite oder der Tastatur von Android. */
@Composable
internal fun AmountInputField(amount: AmountInput, onAmount: (AmountInput) -> Unit) {
    if (LocalNumberPad.current == NumberPad.ANDROID) {
        Box {
            TypedAmount(amount)
            AmountKeyboard(amount, onAmount, Modifier.matchParentSize())
        }
    } else {
        val focus = LocalFocusManager.current
        // Antippen holt den Ziffernblock zurück, wenn gerade der Titel getippt wird.
        val closeTitle = Modifier
            .clickable(remember { MutableInteractionSource() }, indication = null) { focus.clearFocus() }
        TypedAmount(amount, closeTitle)
    }
}

@Composable
private fun TypedAmount(amount: AmountInput, modifier: Modifier = Modifier) {
    val spoken = spokenAmount(amount.money, signed = false)
    val scheme = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.displayLarge
    Text(
        text = "${amount.display}$NBSP${stringResource(R.string.entry_currency)}",
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
        style = style,
        color = if (amount.digits.isEmpty()) scheme.onSurfaceVariant else scheme.onSurface,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = style.fontSize),
    )
}

@Composable
private fun SplitLine(state: EntryEditorState, onSplit: () -> Unit) {
    val draft = state.draft
    val hint = if (draft.persons.isEmpty()) null else splitHint(draft)
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(
                // Gilt der Betrag pro Person, gibt es nichts aufzuteilen.
                enabled = draft.persons.isNotEmpty() && !draft.isEach,
                onClickLabel = stringResource(R.string.entry_split_change),
                role = Role.Button,
                onClick = onSplit,
            )
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = splitSummary(state),
            style = MaterialTheme.typography.bodyMedium,
            color = if (hint == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EditSummary(state: EntryEditorState) {
    val name = state.draft.persons.firstOrNull()?.let(state::shortName).orEmpty()
    val direction = if (state.draft.paidByOther) R.string.entry_edit_outgoing else R.string.entry_edit_incoming
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Text(stringResource(direction, name), style = MaterialTheme.typography.bodyMedium, color = color)
    if (state.entry?.split != null) {
        Text(
            text = stringResource(R.string.entry_edit_part_of_group),
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}
