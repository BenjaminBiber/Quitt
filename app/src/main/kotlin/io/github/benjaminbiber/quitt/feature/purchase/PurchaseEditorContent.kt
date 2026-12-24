package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.ui.components.PageScaffold

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun PurchaseEditorContent(state: PurchaseEditorState, actions: PurchaseEditorActions) {
    PageScaffold(
        title = stringResource(if (state.editing) R.string.purchase_title_edit else R.string.purchase_title_new),
        onBack = actions.onBack,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (state.status) {
                PurchaseEditorStatus.LOADING -> Unit
                PurchaseEditorStatus.MISSING ->
                    PurchaseMissing(stringResource(R.string.purchase_missing), actions.onBack)
                else -> PurchaseForm(
                    draft = state.draft,
                    today = state.today,
                    hint = hint(state.purchase),
                    categories = true,
                    button = stringResource(
                        if (state.editing) R.string.purchase_save_edit else R.string.purchase_save_new,
                    ),
                    canSave = state.canSave,
                    onChange = actions.onChange,
                    onSave = actions.onSave,
                )
            }
        }
    }
}

/** Neu: dass der Betrag warten kann. Mit Positionen: dass er dazukommt. Aufgeteilt: dass Buchungen gleich bleiben. */
@Composable
private fun hint(purchase: Purchase?): String = when {
    purchase == null -> stringResource(R.string.purchase_hint_new)
    purchase.isDistributed -> {
        val shares = purchase.shares.map { stringResource(R.string.purchase_share, it.personName, it.amount.format()) }
        stringResource(R.string.purchase_hint_distributed, shares.joinToString(", "))
    }
    purchase.items.isEmpty() -> stringResource(R.string.purchase_hint_open)
    else -> pluralStringResource(R.plurals.purchase_hint_items, purchase.items.size, purchase.items.size)
}
