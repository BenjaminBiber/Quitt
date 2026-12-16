package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.feature.person.isLargeFont
import io.github.benjaminbiber.quitt.ui.components.icon
import io.github.benjaminbiber.quitt.ui.components.label
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

/** Alle Kategorien auf einen Blick: vier je Zeile, bei großer Schrift zwei. */
@Composable
internal fun CategoryGrid(selected: Category?, onSelect: (Category) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Category.entries.chunked(if (isLargeFont()) 2 else 4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { category ->
                    CategoryTile(category, category == selected, { onSelect(category) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(category: Category, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) scheme.surfaceContainerHigh else scheme.surfaceContainer,
        contentColor = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
        border = if (selected) BorderStroke(1.5.dp, scheme.onSurfaceVariant) else null,
    ) {
        Column(
            modifier = Modifier.heightIn(min = 54.dp).padding(horizontal = 4.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (selected) MaterialTheme.balanceColors.incomingText else scheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(category.label),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
