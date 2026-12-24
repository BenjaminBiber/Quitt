package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.feature.person.isLargeFont
import io.github.benjaminbiber.quitt.ui.components.DialogButton
import io.github.benjaminbiber.quitt.ui.components.icon
import io.github.benjaminbiber.quitt.ui.format.relativeDate
import java.time.LocalDate

/**
 * Anschaffung in der Liste: Kategorie, Titel, Betrag und Datum oder Zahl der Positionen, bei einer
 * aufgeteilten die Personen.
 * [onDistribute] blendet „Aufteilen“ ein, neben der Fläche zum Antippen, bei großer Schrift darunter.
 */
@Composable
internal fun PurchaseRow(purchase: Purchase, today: LocalDate, onClick: () -> Unit, onDistribute: (() -> Unit)?) {
    val label = stringResource(R.string.purchase_distribute)
    val spoken = stringResource(R.string.purchase_distribute_description, purchase.title)
    val distribute = @Composable { modifier: Modifier ->
        if (onDistribute != null) {
            DialogButton(label, onDistribute, modifier.heightIn(min = 48.dp).semantics { contentDescription = spoken })
        }
    }
    if (isLargeFont()) {
        Column(Modifier.fillMaxWidth()) {
            Summary(purchase, today, onClick, Modifier.fillMaxWidth())
            distribute(Modifier.padding(start = 72.dp))
        }
    } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Summary(purchase, today, onClick, Modifier.weight(1f))
            distribute(Modifier.padding(end = 12.dp))
        }
    }
}

@Composable
private fun Summary(purchase: Purchase, today: LocalDate, onClick: () -> Unit, modifier: Modifier) {
    Row(
        modifier = modifier.clickable(
            onClick = onClick,
        ).padding(start = 24.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(purchase.category.icon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.padding(start = 14.dp)) {
            Text(
                text = purchase.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = purchaseLine(purchase, today),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** „129,00 €, gestern“, „62,40 €, 3 Positionen“ oder „62,40 €, mit Lena und Jonas“. */
@Composable
private fun purchaseLine(purchase: Purchase, today: LocalDate): String {
    val names = purchase.shares.map { it.personName.trim().substringBefore(' ') }
    val detail = when (names.size) {
        0 -> when {
            purchase.positionCount == 0 -> return stringResource(R.string.purchase_no_positions)
            purchase.items.isEmpty() -> relativeDate(purchase.date, today)
            else -> pluralStringResource(R.plurals.purchase_positions, purchase.positionCount, purchase.positionCount)
        }
        1 -> stringResource(R.string.purchase_shared_with, names.single())
        else -> stringResource(
            R.string.purchase_shared_with_many,
            names.dropLast(1).joinToString(", "),
            names.last(),
        )
    }
    return stringResource(R.string.purchase_line, purchase.amount.format(), detail)
}
