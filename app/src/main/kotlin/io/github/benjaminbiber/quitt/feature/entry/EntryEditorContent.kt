package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.SegmentedChoice

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun EntryEditorContent(state: EntryEditorState, actions: EntryEditorActions) {
    val title = when {
        state.editing -> R.string.entry_title_edit
        state.distributing -> R.string.entry_title_distribute
        else -> R.string.entry_title_new
    }
    PageScaffold(title = stringResource(title), onBack = actions.onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (state.status) {
                EditorStatus.LOADING -> Unit
                EditorStatus.MISSING -> EntryMissing(state.distributing, actions.onBack)
                EditorStatus.READY, EditorStatus.SAVING, EditorStatus.SAVED -> Editor(state, actions)
            }
        }
    }
}

@Composable
private fun Editor(state: EntryEditorState, actions: EntryEditorActions) {
    var editTitle by rememberSaveable { mutableStateOf(false) }
    var showSplit by rememberSaveable { mutableStateOf(false) }
    KeypadLayout(
        showKeypad = !editTitle && !state.distributing && LocalNumberPad.current == NumberPad.QUITT,
        onKey = { key -> actions.onChange { press(key) } },
        form = { modifier ->
            EntryForm(
                state = state,
                actions = actions,
                editTitle = editTitle,
                onEditTitle = { editTitle = it },
                onSplit = { showSplit = true },
                modifier = modifier,
            )
        },
        button = { SaveButton(state, actions.onSave) },
    )
    if (showSplit && state.draft.persons.isNotEmpty()) {
        SplitSheet(state = state, onChange = actions.onChange, onDismiss = { showSplit = false })
    }
}

@Composable
private fun EntryForm(
    state: EntryEditorState,
    actions: EntryEditorActions,
    editTitle: Boolean,
    onEditTitle: (Boolean) -> Unit,
    onSplit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        PersonChips(state, actions)
        // Eine Anschaffung habe ich bezahlt, und ihr Betrag ist der Gesamtbetrag.
        if (!state.editing && !state.distributing) {
            Spacer(Modifier.height(8.dp))
            if (state.draft.persons.size > 1) AmountChoice(state, actions) else PayerChoice(state, actions)
        }
        Spacer(Modifier.height(18.dp))
        AmountHeader(state, onAmount = { actions.onChange { copy(amount = it) } }, onSplit = onSplit)
        Spacer(Modifier.height(8.dp))
        CategoryGrid(state.draft.category, onSelect = { actions.onChange { toggleCategory(it) } })
        if (editTitle) {
            TitleField(
                title = state.draft.title,
                onTitle = { actions.onChange { copy(title = it) } },
                onDone = { onEditTitle(false) },
            )
        } else {
            DetailChips(
                title = state.draft.title,
                date = state.draft.date,
                today = state.today,
                onEditTitle = { onEditTitle(true) },
                onDate = { actions.onChange { copy(date = it) } },
                repeat = state.draft.repeatInput,
                onRepeat = actions.onRepeat,
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** Bei mehreren Personen habe immer ich bezahlt (FR-12), dann fehlt die Auswahl. */
@Composable
private fun PayerChoice(state: EntryEditorState, actions: EntryEditorActions) {
    val name = state.draft.persons.firstOrNull()?.let(state::shortName).orEmpty()
    SegmentedChoice(
        options = listOf(
            stringResource(R.string.entry_paid_by_me),
            if (name.isEmpty()) {
                stringResource(R.string.entry_paid_by_someone)
            } else {
                stringResource(R.string.entry_paid_by_other, name)
            },
        ),
        selected = if (state.draft.paidByOther) 1 else 0,
        onSelect = { index -> actions.onChange { withPayer(other = index == 1) } },
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}

/** Ob der Betrag geteilt wird oder für jede Person gilt (FR-15). Bei einer Person wäre es dasselbe. */
@Composable
private fun AmountChoice(state: EntryEditorState, actions: EntryEditorActions) {
    SegmentedChoice(
        options = listOf(stringResource(R.string.entry_amount_total), stringResource(R.string.entry_amount_each)),
        selected = if (state.draft.amountEach) 1 else 0,
        onSelect = { index -> actions.onChange { copy(amountEach = index == 1) } },
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}

@Composable
private fun SaveButton(state: EntryEditorState, onSave: () -> Unit) {
    val focus = LocalFocusManager.current
    val text = when {
        state.editing -> R.string.entry_save_edit
        state.distributing -> R.string.entry_save_distribute
        else -> R.string.entry_save_new
    }
    QuittButton(
        text = stringResource(text),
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
