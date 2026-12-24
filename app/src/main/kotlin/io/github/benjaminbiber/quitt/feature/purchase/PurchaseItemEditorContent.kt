package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.PageScaffold

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun PurchaseItemEditorContent(state: PurchaseItemEditorState, actions: PurchaseItemEditorActions) {
    var askDelete by rememberSaveable { mutableStateOf(false) }
    PageScaffold(
        title = stringResource(if (state.editing) R.string.purchase_item_edit else R.string.purchase_item_new),
        onBack = actions.onBack,
        actions = {
            if (state.editing && state.status == PurchaseEditorStatus.READY) {
                IconButton(onClick = { askDelete = true }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.purchase_delete))
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (state.status) {
                PurchaseEditorStatus.LOADING -> Unit
                PurchaseEditorStatus.MISSING ->
                    PurchaseMissing(stringResource(R.string.purchase_item_missing), actions.onBack)
                else -> PurchaseForm(
                    draft = state.draft,
                    today = state.today,
                    hint = stringResource(R.string.purchase_item_hint, state.purchaseTitle),
                    categories = false,
                    button = stringResource(
                        if (state.editing) R.string.purchase_save_edit else R.string.purchase_item_save,
                    ),
                    canSave = state.canSave,
                    onChange = actions.onChange,
                    onSave = actions.onSave,
                )
            }
        }
    }
    if (askDelete) {
        DeleteDialog(
            title = state.baseline.title.ifEmpty { stringResource(R.string.purchase_item) },
            text = stringResource(R.string.purchase_item_delete_text, state.purchaseTitle),
            onDelete = {
                askDelete = false
                actions.onDelete()
            },
            onKeep = { askDelete = false },
        )
    }
}
