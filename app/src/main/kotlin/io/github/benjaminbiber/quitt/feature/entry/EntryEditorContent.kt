package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.ui.components.AmountKeypad
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.SegmentedChoice

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun EntryEditorContent(state: EntryEditorState, actions: EntryEditorActions) {
    val title = if (state.editing) R.string.entry_title_edit else R.string.entry_title_new
    PageScaffold(title = stringResource(title), onBack = actions.onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (state.status) {
                EditorStatus.LOADING -> Unit
                EditorStatus.MISSING -> EntryMissing(actions.onBack)
                EditorStatus.READY, EditorStatus.SAVING, EditorStatus.SAVED -> Editor(state, actions)
            }
        }
    }
}

/**
 * Hochkant scrollt der obere Teil, Ziffernblock und Knopf bleiben stehen. Quer reicht die Höhe dafür nicht,
 * dann steht der Ziffernblock rechts daneben. Mit der Tastatur von Android entfällt er.
 */
@Composable
private fun Editor(state: EntryEditorState, actions: EntryEditorActions) {
    var editTitle by rememberSaveable { mutableStateOf(false) }
    var showSplit by rememberSaveable { mutableStateOf(false) }
    val onKey: (AmountKey) -> Unit = { key -> actions.onChange { press(key) } }
    val showKeypad = !editTitle && LocalNumberPad.current == NumberPad.QUITT
    val form: @Composable (Modifier) -> Unit = { modifier ->
        EntryForm(
            state = state,
            actions = actions,
            editTitle = editTitle,
            onEditTitle = { editTitle = it },
            onSplit = { showSplit = true },
            modifier = modifier,
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight && maxWidth >= WideMinWidth) {
            Row(Modifier.fillMaxSize().imePadding()) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    form(Modifier.weight(1f))
                    SaveButton(state, actions.onSave)
                }
                if (showKeypad) {
                    AmountKeypad(
                        onKey = onKey,
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(end = 20.dp, bottom = 20.dp),
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize().imePadding()) {
                Column(Modifier.weight(1f)) {
                    form(Modifier.weight(1f, fill = false))
                    if (showKeypad) AmountKeypad(onKey, Modifier.padding(horizontal = 20.dp))
                }
                SaveButton(state, actions.onSave)
            }
        }
    }
    if (showSplit && state.draft.persons.isNotEmpty()) {
        SplitSheet(state = state, onChange = actions.onChange, onDismiss = { showSplit = false })
    }
}

private val WideMinWidth = 560.dp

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
        if (!state.editing) {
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
            DetailChips(state, actions, onEditTitle = { onEditTitle(true) })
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
    QuittButton(
        text = stringResource(if (state.editing) R.string.entry_save_edit else R.string.entry_save_new),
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
