package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.feature.entry.CategoryGrid
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.PersonAvatar
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittChip
import io.github.benjaminbiber.quitt.ui.components.SegmentedChoice

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun StandingOrderEditorContent(state: StandingOrderEditorState, actions: StandingOrderEditorActions) {
    val title = if (state.editing) R.string.standing_editor_title_edit else R.string.standing_editor_title_new
    PageScaffold(title = stringResource(title), onBack = actions.onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (state.status) {
                StandingEditorStatus.LOADING -> Unit
                StandingEditorStatus.MISSING -> Missing(actions.onBack)
                else -> Editor(state, actions)
            }
        }
    }
}

@Composable
private fun Editor(state: StandingOrderEditorState, actions: StandingOrderEditorActions) {
    var editAmount by rememberSaveable { mutableStateOf(false) }
    val draft = state.draft
    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PersonChoice(state, actions)
            DirectionChoice(state, actions)
            AmountField(draft.amount, onClick = { editAmount = true })
            OrderTitleField(draft.title, onTitle = { actions.onChange { copy(title = it) } })
            CategoryGrid(draft.category, onSelect = { actions.onChange { copy(category = it) } })
            Heading(R.string.standing_editor_rhythm)
            RecurrencePicker(
                value = draft.recurrence,
                onChange = { actions.onChange { copy(recurrence = it) } },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            RecurrencePreview(
                upcoming = state.upcoming,
                pastDue = state.pastDue,
                asks = state.asks,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            if (draft.problem == StandingOrderProblem.NO_OCCURRENCE) {
                Text(
                    text = stringResource(R.string.standing_editor_no_occurrence),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            Heading(R.string.standing_editor_booking)
            ModeChoice(draft.mode, onMode = { actions.onChange { copy(mode = it) } })
            if (state.editing) EditingSection(state, actions)
        }
        SaveButton(state, actions.onSave)
    }
    if (editAmount) {
        AmountSheet(
            amount = draft.amount,
            onKey = { key -> actions.onChange { copy(amount = amount.press(key)) } },
            onAmount = { actions.onChange { copy(amount = it) } },
            onDismiss = { editAmount = false },
        )
    }
}

/** Gewählte Person mit Avatar, daneben „Person“ zum Auswählen oder Wechseln. */
@Composable
private fun PersonChoice(state: StandingOrderEditorState, actions: StandingOrderEditorActions) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.person?.let { person ->
            QuittChip(
                text = person.name,
                selected = true,
                onClick = actions.onPickPerson,
                leading = { PersonAvatar(person.name, person.photoUri, size = 24.dp) },
            )
        }
        if (state.person == null) {
            QuittChip(
                text = stringResource(R.string.standing_editor_person),
                selected = false,
                onClick = actions.onPickPerson,
                leading = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
    }
}

/** „Lena schuldet mir“ / „Ich schulde Lena“. */
@Composable
private fun DirectionChoice(state: StandingOrderEditorState, actions: StandingOrderEditorActions) {
    val name = state.personName
    SegmentedChoice(
        options = if (name.isEmpty()) {
            listOf(
                stringResource(R.string.standing_editor_owes_me_nobody),
                stringResource(R.string.standing_editor_i_owe_nobody),
            )
        } else {
            listOf(
                stringResource(R.string.standing_editor_owes_me, name),
                stringResource(R.string.standing_editor_i_owe, name),
            )
        },
        selected = if (state.draft.owedToMe) 0 else 1,
        onSelect = { index -> actions.onChange { copy(owedToMe = index == 0) } },
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}

@Composable
private fun Heading(text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = 24.dp, end = 24.dp, top = 12.dp)
            .semantics { heading() },
    )
}

/** Beim Ändern: Hinweis, Pausieren oder Fortsetzen, Löschen mit Rückfrage. */
@Composable
private fun EditingSection(state: StandingOrderEditorState, actions: StandingOrderEditorActions) {
    var askDelete by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(
                if (state.paused) R.string.standing_editor_paused_hint else R.string.standing_editor_future_only,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        EditingButtons(
            paused = state.paused,
            enabled = state.status == StandingEditorStatus.READY,
            onPauseToggle = if (state.paused) actions.onResume else actions.onPause,
            onDelete = { askDelete = true },
        )
    }
    if (askDelete) {
        DeleteDialog(
            onConfirm = {
                askDelete = false
                actions.onDelete()
            },
            onDismiss = { askDelete = false },
        )
    }
}

@Composable
private fun SaveButton(state: StandingOrderEditorState, onSave: () -> Unit) {
    val focus = LocalFocusManager.current
    QuittButton(
        text = stringResource(
            if (state.editing) R.string.standing_editor_save_edit else R.string.standing_editor_save_new,
        ),
        onClick = {
            focus.clearFocus()
            onSave()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .heightIn(min = 58.dp),
        enabled = state.canSave,
    )
}

@Composable
private fun Missing(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.standing_editor_missing),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        QuittButton(text = stringResource(R.string.standing_editor_back), onClick = onBack)
    }
}
