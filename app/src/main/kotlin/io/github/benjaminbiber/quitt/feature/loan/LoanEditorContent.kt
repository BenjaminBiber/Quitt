package io.github.benjaminbiber.quitt.feature.loan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun LoanEditorContent(state: LoanEditorState, actions: LoanEditorActions) {
    val lent = state.draft.direction == LoanDirection.LENT
    val title = when {
        state.editing -> R.string.loan_title_edit
        lent -> R.string.loan_title_lend
        else -> R.string.loan_title_borrow
    }
    PageScaffold(title = stringResource(title), onBack = actions.onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (state.status) {
                LoanEditorStatus.LOADING -> Unit
                LoanEditorStatus.MISSING -> Missing(actions.onBack)
                else -> Editor(state, actions)
            }
        }
    }
}

@Composable
private fun Editor(state: LoanEditorState, actions: LoanEditorActions) {
    val draft = state.draft
    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PersonChoice(state, onPick = actions.onPickPerson)
            DirectionChoice(state, onDirection = { actions.onChange { copy(direction = it) } })
            LoanPhotoField(
                photoUri = draft.photoUri,
                photo = state.photo,
                onTake = actions.onTakePhoto,
                onPick = actions.onPickPhoto,
                onRemove = { actions.onChange { copy(photoUri = null) } },
            )
            ThingField(draft, onTitle = { actions.onChange { copy(title = it) } })
            ReasonField(draft.reason, onReason = { actions.onChange { copy(reason = it) } })
            SinceChoice(state, onDate = { actions.onChange { copy(lentOn = it) } })
            Heading(R.string.loan_term)
            LoanTermChoice(draft, state.today, onTerm = { actions.onChange { copy(term = it) } })
            if (state.editing) LoanEditingSection(state, actions)
        }
        SaveButton(state, actions.onSave)
    }
}

@Composable
private fun SaveButton(state: LoanEditorState, onSave: () -> Unit) {
    val focus = LocalFocusManager.current
    val text = when {
        state.editing -> R.string.loan_save_edit
        state.draft.direction == LoanDirection.LENT -> R.string.loan_save_lend
        else -> R.string.loan_save_borrow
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

@Composable
private fun Missing(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.loan_missing),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        QuittButton(text = stringResource(R.string.loan_back), onClick = onBack)
    }
}
