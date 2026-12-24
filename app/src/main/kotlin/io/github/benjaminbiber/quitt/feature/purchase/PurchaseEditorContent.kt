package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.feature.entry.AmountInputField
import io.github.benjaminbiber.quitt.feature.entry.CategoryGrid
import io.github.benjaminbiber.quitt.feature.entry.DetailChips
import io.github.benjaminbiber.quitt.feature.entry.KeypadLayout
import io.github.benjaminbiber.quitt.feature.entry.TitleField
import io.github.benjaminbiber.quitt.ui.components.DialogButton
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun PurchaseEditorContent(state: PurchaseEditorState, actions: PurchaseEditorActions) {
    var askDelete by rememberSaveable { mutableStateOf(false) }
    PageScaffold(
        title = stringResource(if (state.editing) R.string.purchase_title_edit else R.string.purchase_title_new),
        onBack = actions.onBack,
        actions = {
            if (state.purchase != null && state.status == PurchaseEditorStatus.READY) {
                IconButton(onClick = { askDelete = true }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.purchase_delete))
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (state.status) {
                PurchaseEditorStatus.LOADING -> Unit
                PurchaseEditorStatus.MISSING -> Missing(actions.onBack)
                else -> Editor(state, actions)
            }
        }
    }
    if (askDelete && state.purchase != null) {
        DeleteDialog(
            purchase = state.purchase,
            onDelete = {
                askDelete = false
                actions.onDelete()
            },
            onKeep = { askDelete = false },
        )
    }
}

@Composable
private fun Editor(state: PurchaseEditorState, actions: PurchaseEditorActions) {
    var editTitle by rememberSaveable { mutableStateOf(false) }
    KeypadLayout(
        showKeypad = !editTitle && LocalNumberPad.current == NumberPad.QUITT,
        onKey = { key -> actions.onChange { press(key) } },
        form = { modifier -> Form(state, actions, editTitle, onEditTitle = { editTitle = it }, modifier) },
        button = { SaveButton(state, actions.onSave) },
    )
}

@Composable
private fun Form(
    state: PurchaseEditorState,
    actions: PurchaseEditorActions,
    editTitle: Boolean,
    onEditTitle: (Boolean) -> Unit,
    modifier: Modifier,
) {
    val draft = state.draft
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Box(Modifier.padding(horizontal = 20.dp)) {
            AmountInputField(draft.amount, onAmount = { actions.onChange { copy(amount = it) } })
        }
        Text(
            text = hint(state.purchase),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        CategoryGrid(draft.category, onSelect = { actions.onChange { toggleCategory(it) } })
        if (editTitle) {
            TitleField(
                title = draft.title,
                onTitle = { actions.onChange { copy(title = it) } },
                onDone = { onEditTitle(false) },
            )
        } else {
            DetailChips(
                title = draft.title,
                date = draft.date,
                today = state.today,
                onEditTitle = { onEditTitle(true) },
                onDate = { actions.onChange { copy(date = it) } },
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** Offen: dass es noch niemand schuldet. Aufgeteilt: wer wie viel trägt und dass Änderungen dort nichts bewirken. */
@Composable
private fun hint(purchase: Purchase?): String {
    if (purchase == null || !purchase.isDistributed) return stringResource(R.string.purchase_hint_open)
    val shares = purchase.shares.map { stringResource(R.string.purchase_share, it.personName, it.amount.format()) }
    return stringResource(R.string.purchase_hint_distributed, shares.joinToString(", "))
}

@Composable
private fun SaveButton(state: PurchaseEditorState, onSave: () -> Unit) {
    val focus = LocalFocusManager.current
    QuittButton(
        text = stringResource(if (state.editing) R.string.purchase_save_edit else R.string.purchase_save_new),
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
private fun DeleteDialog(purchase: Purchase, onDelete: () -> Unit, onKeep: () -> Unit) {
    val text = if (purchase.isDistributed) R.string.purchase_delete_text_distributed else R.string.purchase_delete_text
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.purchase_delete_title, purchase.title)) },
        text = { Text(stringResource(text)) },
        confirmButton = { DialogButton(stringResource(R.string.purchase_delete), onDelete) },
        dismissButton = { DialogButton(stringResource(R.string.purchase_delete_cancel), onKeep) },
    )
}

@Composable
private fun Missing(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.purchase_missing),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        QuittButton(text = stringResource(R.string.purchase_back), onClick = onBack)
    }
}
