package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle

/** Die Buchung wurde inzwischen gelöscht oder, mit [purchase], die Anschaffung gelöscht oder schon aufgeteilt. */
@Composable
internal fun EntryMissing(purchase: Boolean, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(if (purchase) R.string.entry_missing_purchase else R.string.entry_missing),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        QuittButton(stringResource(R.string.entry_missing_back), onBack, style = QuittButtonStyle.Secondary)
    }
}
