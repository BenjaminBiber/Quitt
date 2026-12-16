package io.github.benjaminbiber.quitt.feature.insights

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.insights.MonthTotal
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.components.displayText
import io.github.benjaminbiber.quitt.ui.components.spokenAmount
import io.github.benjaminbiber.quitt.ui.theme.balanceColors
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val MARGIN = 20.dp
private val MIN_COLUMN = 48.dp
private val MAX_COLUMN = 88.dp
private val BAR_WIDTH = 30.dp
private val BAR_HEIGHT = 130.dp
private val VALUE_GAP = 6.dp
private const val MUTED = 0.35f

/**
 * Ein Balken je Monat auf einer Nulllinie. Über dem gewählten steht der Wert, ohne Auswahl über dem höchsten,
 * damit die Höhen auch dann einen Maßstab haben. Passen nicht alle Monate nebeneinander, lässt sich das
 * Diagramm waagrecht schieben und beginnt beim neuesten.
 */
@Composable
internal fun MonthBars(
    months: List<MonthTotal>,
    selected: YearMonth?,
    onMonth: (YearMonth) -> Unit,
    growth: () -> Float,
    modifier: Modifier = Modifier,
) {
    val max = months.maxOf { it.spent }
    val labelled = months.find { it.month == selected } ?: months.last { it.spent == max }.takeIf { max.isPositive }
    val lineColor = MaterialTheme.colorScheme.outline
    val valueHeight = with(LocalDensity.current) { MaterialTheme.typography.titleMedium.lineHeight.toDp() }
    val plotHeight = valueHeight + VALUE_GAP + BAR_HEIGHT
    BoxWithConstraints(modifier.fillMaxWidth().padding(top = 16.dp)) {
        val column = ((maxWidth - MARGIN * 2) / months.size).coerceIn(MIN_COLUMN, MAX_COLUMN)
        key(months.first().month, months.size) {
            Box(
                // Startwert jenseits des Endes: Der Zustand begrenzt ihn selbst auf den neuesten Monat.
                Modifier.horizontalScroll(rememberScrollState(Int.MAX_VALUE)).padding(horizontal = MARGIN),
            ) {
                Row(
                    Modifier.drawBehind {
                        val y = plotHeight.toPx()
                        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    },
                ) {
                    months.forEach { item ->
                        MonthColumn(
                            item = item,
                            fraction = item.spent.fractionOf(max),
                            selected = item.month == selected,
                            muted = selected != null && item.month != selected,
                            plotHeight = plotHeight,
                            growth = growth,
                            onClick = { onMonth(item.month) },
                            modifier = Modifier.width(column),
                        )
                    }
                }
                if (labelled != null) {
                    ValueLabel(
                        amount = labelled.spent,
                        center = column * (months.indexOf(labelled) + 0.5f),
                        bottom = plotHeight - BAR_HEIGHT * labelled.spent.fractionOf(max) - VALUE_GAP,
                        chartWidth = column * months.size,
                    )
                }
            }
        }
    }
}

private fun Money.fractionOf(max: Money): Float = if (max.isZero) 0f else cents.toFloat() / max.cents

@Composable
private fun MonthColumn(
    item: MonthTotal,
    fraction: Float,
    selected: Boolean,
    muted: Boolean,
    plotHeight: Dp,
    growth: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val name = item.month.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.GERMANY)
    val spoken = stringResource(R.string.insights_month_spoken, name, spokenAmount(item.spent, signed = false))
    val action = stringResource(if (selected) R.string.insights_month_unselect else R.string.insights_month_select)
    val fill = MaterialTheme.colorScheme.primary.copy(alpha = if (muted) MUTED else 1f)
    val outline = MaterialTheme.balanceColors.incomingText.copy(alpha = if (muted) MUTED * 2 else 1f)
    Column(
        modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = action, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = spoken
                this.selected = selected
            },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(plotHeight)
                .drawBehind { drawBar(fraction, growth(), fill, outline) },
        )
        Text(
            text = item.month.month.getDisplayName(TextStyle.SHORT_STANDALONE, Locale.GERMANY).removeSuffix("."),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clearAndSetSemantics {},
        )
    }
}

/** Balken von der Nulllinie nach oben, oben gerundet. Der Umriss hält ihn auch im hellen Design erkennbar. */
private fun DrawScope.drawBar(fraction: Float, growth: Float, fill: Color, outline: Color) {
    if (fraction <= 0f || growth <= 0f) return
    val stroke = 1.dp.toPx()
    val width = BAR_WIDTH.toPx()
    // Auch ein sehr kleiner Betrag bleibt von null unterscheidbar.
    val height = (BAR_HEIGHT.toPx() * fraction).coerceAtLeast(4.dp.toPx()) * growth
    if (height <= stroke) return
    val radius = CornerRadius(minOf(8.dp.toPx(), height / 2))
    val rect = Rect(Offset((size.width - width) / 2, size.height - height), Size(width, height)).deflate(stroke / 2)
    val path = Path().apply { addRoundRect(RoundRect(rect, topLeft = radius, topRight = radius)) }
    drawPath(path, fill)
    drawPath(path, outline, style = Stroke(stroke))
}

/** Wert mittig über dem Balken, am Rand so weit verschoben, dass er ganz zu sehen ist. */
@Composable
private fun ValueLabel(amount: Money, center: Dp, bottom: Dp, chartWidth: Dp) {
    Text(
        text = amount.displayText(signed = false),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints())
                val free = (chartWidth.roundToPx() - placeable.width).coerceAtLeast(0)
                val x = (center.toPx() - placeable.width / 2f).roundToInt().coerceIn(0, free)
                layout(0, 0) { placeable.place(x, bottom.roundToPx() - placeable.height) }
            }
            // Der Balken selbst nennt Monat und Betrag.
            .clearAndSetSemantics {},
    )
}
