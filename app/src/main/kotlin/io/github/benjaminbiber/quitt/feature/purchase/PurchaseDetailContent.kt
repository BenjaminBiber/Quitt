package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.feature.person.isLargeFont
import io.github.benjaminbiber.quitt.ui.components.AmountText
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle
import io.github.benjaminbiber.quitt.ui.components.SectionLabel
import io.github.benjaminbiber.quitt.ui.components.rowAmountStyle
import io.github.benjaminbiber.quitt.ui.format.relativeDate
import java.time.LocalDate

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun PurchaseDetailContent(state: PurchaseDetailState, actions: PurchaseDetailActions) {
    val content = state as? PurchaseDetailState.Content
    var askDelete by rememberSaveable { mutableStateOf(false) }
    PageScaffold(
        title = content?.purchase?.title.takeUnless { isLargeFont() },
        onBack = actions.onBack,
        actions = {
            if (content != null) {
                IconButton(onClick = actions.onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.purchase_edit))
                }
                IconButton(onClick = { askDelete = true }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.purchase_delete))
                }
            }
        },
        bottomBar = { if (content != null && !content.purchase.isDistributed) Buttons(content.purchase, actions) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (content != null) Positions(content.purchase, content.today, actions)
        }
    }
    if (askDelete && content != null) {
        val distributed = content.purchase.isDistributed
        DeleteDialog(
            title = content.purchase.title,
            text = stringResource(
                if (distributed) R.string.purchase_delete_text_distributed else R.string.purchase_delete_text,
            ),
            onDelete = {
                askDelete = false
                actions.onDelete()
            },
            onKeep = { askDelete = false },
        )
    }
}

/** Ein Betrag direkt an der Anschaffung steht als erste Zeile unter ihrem eigenen Titel. */
@Composable
private fun Positions(purchase: Purchase, today: LocalDate, actions: PurchaseDetailActions) {
    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "header") { Total(purchase) }
        if (purchase.isDistributed) {
            item(key = "shares") { SectionLabel(stringResource(R.string.purchase_section_shares)) }
            items(purchase.shares) { AmountRow(it.personName, null, it.amount, onClick = null) }
        }
        if (purchase.positionCount > 0) {
            item(key = "positions") {
                val count = purchase.positionCount
                SectionLabel(pluralStringResource(R.plurals.purchase_positions, count, count))
            }
        }
        if (purchase.ownAmount.isPositive) {
            item(key = "own") {
                AmountRow(purchase.title, relativeDate(purchase.date, today), purchase.ownAmount, actions.onEdit)
            }
        }
        items(purchase.items, key = { it.id.value }) { item ->
            AmountRow(
                title = item.title,
                detail = relativeDate(item.date, today),
                amount = item.amount,
                onClick = { actions.onOpenItem(item.id) }.takeUnless { purchase.isDistributed },
            )
        }
        item(key = "note") { Note(purchase) }
    }
}

/** Bei großer Schrift steht auch der Titel hier, neben den Knöpfen oben würde er mitten im Wort umbrechen. */
@Composable
private fun Total(purchase: Purchase) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 4.dp, bottom = 8.dp)) {
        if (isLargeFont()) {
            Text(
                text = purchase.title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        AmountText(
            amount = purchase.amount,
            neutral = true,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = stringResource(
                if (purchase.isDistributed) R.string.purchase_distributed else R.string.purchase_total,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Ohne Positionen: was hierher gehört. Aufgeteilt: warum sich die Positionen nicht mehr ändern lassen. */
@Composable
private fun Note(purchase: Purchase) {
    val text = when {
        purchase.isDistributed -> R.string.purchase_note_distributed
        purchase.items.isEmpty() -> R.string.purchase_note_empty
        else -> return
    }
    Text(
        text = stringResource(text),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun AmountRow(title: String, detail: String?, amount: Money, onClick: (() -> Unit)?) {
    val large = isLargeFont()
    val amountText = @Composable { AmountText(amount, neutral = true, style = rowAmountStyle()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 48.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (large) amountText()
        }
        if (!large) amountText()
    }
}

/** „Aufteilen“ erst, wenn es einen Betrag gibt. Bei großer Schrift stehen die Knöpfe untereinander. */
@Composable
private fun Buttons(purchase: Purchase, actions: PurchaseDetailActions) {
    val outer = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp)
    val add = @Composable { modifier: Modifier ->
        QuittButton(
            text = stringResource(R.string.purchase_item),
            onClick = actions.onAddItem,
            modifier = modifier.heightIn(min = 58.dp),
            icon = Icons.Rounded.Add,
            style = if (purchase.canDistribute) QuittButtonStyle.Secondary else QuittButtonStyle.Primary,
        )
    }
    val distribute = @Composable { modifier: Modifier ->
        if (purchase.canDistribute) {
            QuittButton(
                text = stringResource(R.string.purchase_distribute),
                onClick = actions.onDistribute,
                modifier = modifier.heightIn(min = 58.dp),
            )
        }
    }
    if (isLargeFont()) {
        Column(outer, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            add(Modifier.fillMaxWidth())
            distribute(Modifier.fillMaxWidth())
        }
    } else {
        Row(outer, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            add(Modifier.weight(1f))
            distribute(Modifier.weight(1f))
        }
    }
}
