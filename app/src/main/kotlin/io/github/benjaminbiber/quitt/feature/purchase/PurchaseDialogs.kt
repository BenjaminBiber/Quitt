package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.DialogButton
import io.github.benjaminbiber.quitt.ui.components.QuittButton

/** Rückfrage vor dem Löschen einer Anschaffung oder Position. */
@Composable
internal fun DeleteDialog(title: String, text: String, onDelete: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.purchase_delete_title, title)) },
        text = { Text(text) },
        confirmButton = { DialogButton(stringResource(R.string.purchase_delete), onDelete) },
        dismissButton = { DialogButton(stringResource(R.string.purchase_delete_cancel), onKeep) },
    )
}

/** Statt des Editors, wenn sich nichts mehr ändern lässt. */
@Composable
internal fun PurchaseMissing(text: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        QuittButton(text = stringResource(R.string.purchase_back), onClick = onBack)
    }
}
