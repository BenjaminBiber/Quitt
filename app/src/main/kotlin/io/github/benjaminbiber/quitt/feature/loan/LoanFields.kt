package io.github.benjaminbiber.quitt.feature.loan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.ui.components.DateDialog
import io.github.benjaminbiber.quitt.ui.components.PersonAvatar
import io.github.benjaminbiber.quitt.ui.components.QuittChip
import io.github.benjaminbiber.quitt.ui.components.SegmentedChoice
import io.github.benjaminbiber.quitt.ui.components.quittFieldColors
import io.github.benjaminbiber.quitt.ui.format.relativeDate
import java.time.LocalDate
import java.util.Locale

private const val MAX_TITLE = 80
private const val MAX_REASON = 200
private const val REASON_LINES = 3

/** Gewählte Person mit Avatar, sonst „Person“ zum Auswählen; Antippen wechselt sie. */
@Composable
internal fun PersonChoice(state: LoanEditorState, onPick: () -> Unit) {
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        val person = state.person
        if (person != null) {
            QuittChip(
                text = person.name,
                selected = true,
                onClick = onPick,
                leading = { PersonAvatar(person.name, person.photoUri, size = 24.dp) },
            )
        } else {
            QuittChip(
                text = stringResource(R.string.loan_person),
                selected = false,
                onClick = onPick,
                leading = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
    }
}

/** „Ich leihe Lena“ / „Lena leiht mir“. */
@Composable
internal fun DirectionChoice(state: LoanEditorState, onDirection: (LoanDirection) -> Unit) {
    val name = state.personName
    SegmentedChoice(
        options = if (name.isEmpty()) {
            listOf(stringResource(R.string.loan_lend_nobody), stringResource(R.string.loan_borrow_nobody))
        } else {
            listOf(stringResource(R.string.loan_lend_to, name), stringResource(R.string.loan_borrow_from, name))
        },
        selected = if (state.draft.direction == LoanDirection.LENT) 0 else 1,
        onSelect = { index -> onDirection(if (index == 0) LoanDirection.LENT else LoanDirection.BORROWED) },
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}

/** „Was?“; solange weder Titel noch Foto da sind, steht darunter, dass eins von beiden genügt. */
@Composable
internal fun ThingField(draft: LoanDraft, onTitle: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = draft.title,
        onValueChange = { onTitle(it.take(MAX_TITLE)) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        label = { Text(stringResource(R.string.loan_name)) },
        placeholder = { Text(stringResource(R.string.loan_name_hint)) },
        supportingText = if (draft.problem == LoanProblem.NO_THING) {
            { Text(stringResource(R.string.loan_need_thing)) }
        } else {
            null
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = quittFieldColors(),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }),
    )
}

/** „Grund“, freiwillig, bis zu drei Zeilen. */
@Composable
internal fun ReasonField(reason: String, onReason: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = reason,
        onValueChange = { onReason(it.take(MAX_REASON)) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        label = { Text(stringResource(R.string.loan_reason)) },
        placeholder = { Text(stringResource(R.string.loan_reason_hint)) },
        maxLines = REASON_LINES,
        shape = MaterialTheme.shapes.medium,
        colors = quittFieldColors(),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
    )
}

/** „Seit heute“; der Kalender reicht nicht über heute hinaus. */
@Composable
internal fun SinceChoice(state: LoanEditorState, onDate: (LocalDate) -> Unit) {
    var pickDate by rememberSaveable { mutableStateOf(false) }
    val lentOn = state.draft.lentOn
    // Abstand nach oben, damit die Berührungsfläche des Chips nicht ins Feld „Grund“ reicht.
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.loan_since),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        QuittChip(
            text = relativeDate(lentOn, state.today).replaceFirstChar { it.titlecase(Locale.GERMANY) },
            selected = lentOn != state.today,
            onClick = { pickDate = true },
            leading = {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
            },
        )
    }
    if (pickDate) {
        DateDialog(
            date = lentOn,
            onDate = {
                pickDate = false
                onDate(it)
            },
            onDismiss = { pickDate = false },
            latest = state.today,
        )
    }
}

@Composable
internal fun Heading(text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = 24.dp, end = 24.dp, top = 12.dp)
            .semantics { heading() },
    )
}
