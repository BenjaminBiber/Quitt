package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme

/** Leere Seite, die zum ersten Schritt einlädt: Quitte, kurzer Text, ein Knopf. */
@Composable
fun EmptyState(text: String, actionLabel: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_quince),
            contentDescription = null,
            modifier = Modifier.size(96.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        QuittButton(text = actionLabel, onClick = onAction, icon = Icons.Rounded.Add)
    }
}

@Preview(widthDp = 392)
@Composable
private fun EmptyStatePreview() {
    QuittTheme(darkTheme = true) {
        EmptyState(
            text = "Noch nichts angeschrieben. Wer hat zuletzt für wen bezahlt?",
            actionLabel = "Anschreiben",
            onAction = {},
        )
    }
}
