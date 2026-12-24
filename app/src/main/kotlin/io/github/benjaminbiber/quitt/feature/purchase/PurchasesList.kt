package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.ui.components.AmountText
import io.github.benjaminbiber.quitt.ui.components.GroupToggle
import io.github.benjaminbiber.quitt.ui.components.SectionLabel

/** Platz am Listenende, damit der Hauptknopf nie die letzte Zeile verdeckt. */
private val LIST_END_PADDING = 104.dp

/** Summe, offene Anschaffungen mit „Aufteilen“, aufgeteilte eingeklappt; der Kopf scrollt mit. */
@Composable
internal fun PurchasesList(
    state: PurchasesState.Content,
    listState: LazyListState,
    onOpen: (PurchaseId) -> Unit,
    onDistribute: (PurchaseId) -> Unit,
) {
    var distributedExpanded by rememberSaveable { mutableStateOf(false) }
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = LIST_END_PADDING)) {
        item(key = "header") { OpenTotal(state.openTotal, allDistributed = state.open.isEmpty()) }
        if (state.open.isNotEmpty()) {
            item(key = "open") { SectionLabel(stringResource(R.string.purchase_section_open)) }
            items(state.open, key = { it.id.value }) { purchase ->
                PurchaseRow(
                    purchase = purchase,
                    today = state.today,
                    onClick = { onOpen(purchase.id) },
                    onDistribute = { onDistribute(purchase.id) }.takeIf { purchase.canDistribute },
                )
            }
        }
        if (state.distributed.isNotEmpty()) {
            item(key = "distributed") {
                GroupToggle(
                    text = stringResource(R.string.purchase_section_distributed, state.distributed.size),
                    expanded = distributedExpanded,
                    onToggle = { distributedExpanded = !distributedExpanded },
                )
            }
            if (distributedExpanded) {
                items(state.distributed, key = { it.id.value }) { purchase ->
                    PurchaseRow(purchase, state.today, onClick = { onOpen(purchase.id) }, onDistribute = null)
                }
            }
        }
    }
}

/** Grau statt gelb: Das Geld schuldet mir noch niemand. */
@Composable
private fun OpenTotal(total: Money, allDistributed: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 4.dp, bottom = 8.dp)) {
        AmountText(
            amount = total,
            neutral = true,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = stringResource(if (allDistributed) R.string.purchase_total_zero else R.string.purchase_total),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
