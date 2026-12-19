package io.github.benjaminbiber.quitt.feature.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.components.BalanceScale
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle

/** Noch niemand angeschrieben: waagrechte Waage mit leeren Schalen, Einladung, „Anschreiben“ und „Verleihen“. */
@Composable
internal fun OverviewEmpty(onAdd: () -> Unit, onLend: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        BalanceScale(incoming = Money.ZERO, outgoing = Money.ZERO, modifier = Modifier.fillMaxWidth())
        Text(
            text = stringResource(R.string.overview_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            QuittButton(text = stringResource(R.string.overview_add), onClick = onAdd, icon = Icons.Rounded.Add)
            QuittButton(
                text = stringResource(R.string.overview_lend),
                onClick = onLend,
                icon = Icons.Rounded.Inventory2,
                style = QuittButtonStyle.Secondary,
            )
        }
    }
}
