package io.github.benjaminbiber.quitt.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.insights.CategoryTotal
import io.github.benjaminbiber.quitt.ui.components.displayText
import io.github.benjaminbiber.quitt.ui.components.icon
import io.github.benjaminbiber.quitt.ui.components.label
import io.github.benjaminbiber.quitt.ui.components.spokenAmount
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

/** Ab dieser Schriftgröße stehen Betrag und Anteil unter dem Namen. */
private const val STACKED_FONT_SCALE = 1.5f

/** Kategorien als waagrechte Balken in einer Farbe; die Länge bezieht sich auf die größte Kategorie. */
@Composable
internal fun CategoryBars(categories: List<CategoryTotal>, growth: () -> Float, modifier: Modifier = Modifier) {
    val max = categories.maxOf { it.spent }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .semantics { collectionInfo = CollectionInfo(rowCount = categories.size, columnCount = 1) },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        categories.forEachIndexed { index, item ->
            CategoryBar(item, index, item.spent.cents.toFloat() / max.cents, growth)
        }
    }
}

@Composable
private fun CategoryBar(item: CategoryTotal, index: Int, fraction: Float, growth: () -> Float) {
    val name = stringResource(item.category.label)
    val percent = if (item.percent == 0) {
        stringResource(R.string.insights_percent_tiny)
    } else {
        stringResource(R.string.insights_percent, item.percent)
    }
    val spoken =
        stringResource(R.string.insights_category_spoken, name, spokenAmount(item.spent, signed = false), percent)
    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = spoken
            collectionItemInfo = CollectionItemInfo(index, 1, 0, 1)
        },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = item.category.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (LocalDensity.current.fontScale >= STACKED_FONT_SCALE) {
                CategoryName(name)
                CategoryValue(item, percent)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryName(name, Modifier.weight(1f))
                    CategoryValue(item, percent)
                }
            }
            Bar(fraction, growth)
        }
    }
}

@Composable
private fun CategoryName(name: String, modifier: Modifier = Modifier) {
    Text(
        text = name,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

@Composable
private fun CategoryValue(item: CategoryTotal, percent: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = item.spent.displayText(signed = false),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = percent,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Bar(fraction: Float, growth: () -> Float) {
    val fill = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.balanceColors.incomingText
    Spacer(
        Modifier.fillMaxWidth().height(10.dp).drawBehind {
            val stroke = 1.dp.toPx()
            // Auch ein sehr kleiner Anteil bleibt als Punkt sichtbar.
            val width = (size.width * fraction * growth()).coerceAtLeast(size.height)
            inset(stroke / 2) {
                val bar = Size(width - stroke, size.height)
                val radius = CornerRadius(size.height / 2)
                drawRoundRect(fill, size = bar, cornerRadius = radius)
                drawRoundRect(outline, size = bar, cornerRadius = radius, style = Stroke(stroke))
            }
        },
    )
}
