package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.standing.PendingOccurrence
import io.github.benjaminbiber.quitt.ui.components.AmountText
import io.github.benjaminbiber.quitt.ui.components.SectionLabel

/** Platz am Listenende, damit der Hauptknopf nie die letzte Zeile verdeckt. */
private val LIST_END_PADDING = 104.dp

/** Kopf und alle Abschnitte in einer Liste; der Kopf scrollt mit. */
@Composable
internal fun StandingOrdersList(
    state: StandingOrdersState.Content,
    listState: LazyListState,
    onAnswer: (PendingOccurrence, Boolean) -> Unit,
    onOpen: (StandingOrderId) -> Unit,
) {
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = LIST_END_PADDING)) {
        item(key = "header") { MonthlyHeader(state.monthly) }
        if (state.pending.isNotEmpty()) {
            item(key = "pending") { SectionLabel(stringResource(R.string.standing_section_pending)) }
            items(state.pending, key = { "pending-${it.order.id.value}" }) { occurrence ->
                PendingCard(occurrence, state.today, onAnswer)
            }
        }
        section("automatic", R.string.standing_section_automatic, state.automatic, muted = false, onOpen)
        section("ask", R.string.standing_section_ask, state.ask, muted = false, onOpen)
        section("paused", R.string.standing_section_paused, state.paused, muted = true, onOpen)
        section("ended", R.string.standing_section_ended, state.ended, muted = true, onOpen)
    }
}

private fun LazyListScope.section(
    key: String,
    label: Int,
    rows: List<StandingOrderItem>,
    muted: Boolean,
    onOpen: (StandingOrderId) -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = key) { SectionLabel(stringResource(label)) }
    items(rows, key = { it.order.id.value }) { item ->
        StandingOrderListRow(item, muted, onClick = { onOpen(item.order.id) })
    }
}

/** „+ 11,49 €“ und darunter, ob das jeden Monat dazukommt oder abgeht. */
@Composable
private fun MonthlyHeader(monthly: Money) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 4.dp, bottom = 8.dp)) {
        AmountText(
            amount = monthly,
            signed = !monthly.isZero,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
        )
        val text = when {
            monthly.isPositive -> R.string.standing_monthly_incoming
            monthly.isNegative -> R.string.standing_monthly_outgoing
            else -> R.string.standing_monthly_zero
        }
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
