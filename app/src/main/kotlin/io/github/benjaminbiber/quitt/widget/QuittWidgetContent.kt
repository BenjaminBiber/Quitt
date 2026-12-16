package io.github.benjaminbiber.quitt.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.theme.DarkBalanceColors
import io.github.benjaminbiber.quitt.ui.theme.DarkColors
import io.github.benjaminbiber.quitt.ui.theme.LightBalanceColors
import io.github.benjaminbiber.quitt.ui.theme.LightColors

private val widgetColors = ColorProviders(light = LightColors, dark = DarkColors)
private val incomingText = ColorProvider(LightBalanceColors.incomingText, DarkBalanceColors.incomingText)
private val outgoingText = ColorProvider(LightBalanceColors.outgoingText, DarkBalanceColors.outgoingText)

/** Inhalt des Widgets. Glance kann die App-Schriften nicht laden, deshalb die Systemschrift. */
@Composable
internal fun QuittWidgetContent(state: WidgetState) {
    val context = LocalContext.current
    val metrics = WidgetMetrics(LocalSize.current, context.resources.configuration.fontScale)
    GlanceTheme(colors = widgetColors) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(
                    ImageProvider(R.drawable.widget_surface),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.background),
                )
                .clickable(actionStartActivity(WidgetIntents.overview(context)))
                .padding(horizontal = WidgetMetrics.PADDING, vertical = metrics.verticalPadding),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                WidgetState.Locked -> Locked(metrics)
                is WidgetState.Content -> Row(GlanceModifier.fillMaxSize()) {
                    Total(state.total, metrics)
                    if (metrics.wide) {
                        Spacer(GlanceModifier.width(WidgetMetrics.GAP))
                        People(state.people, metrics, GlanceModifier.defaultWeight().fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun Locked(metrics: WidgetMetrics) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            provider = ImageProvider(R.drawable.ic_quince),
            contentDescription = null,
            modifier = GlanceModifier.size(if (metrics.low) 40.dp else 64.dp),
        )
        Text(
            text = string(R.string.widget_locked),
            style = TextStyle(
                color = GlanceTheme.colors.onBackground,
                fontSize = metrics.labelSize,
                textAlign = TextAlign.Center,
            ),
        )
    }
}

@Composable
private fun Total(total: Money, metrics: WidgetMetrics) {
    val context = LocalContext.current
    val amount = total.abs().format()
    val headline = when {
        total.isZero -> R.string.overview_headline_zero
        metrics.shortHeadline -> direction(total)
        total.isPositive -> R.string.overview_headline_positive
        else -> R.string.overview_headline_negative
    }
    Column(GlanceModifier.width(metrics.totalWidth).fillMaxHeight()) {
        Text(
            text = string(headline),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = metrics.labelSize),
            maxLines = 2,
        )
        Text(
            text = amount,
            style = TextStyle(
                color = GlanceTheme.colors.onBackground,
                fontSize = metrics.amountSize(amount),
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Spacer(GlanceModifier.defaultWeight())
        Box(
            modifier = GlanceModifier
                .size(WidgetMetrics.BUTTON)
                .background(
                    ImageProvider(R.drawable.widget_button),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                )
                .clickable(actionStartActivity(WidgetIntents.newEntry(context))),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_add),
                contentDescription = string(R.string.widget_add),
                modifier = GlanceModifier.size(24.dp),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
            )
        }
    }
}

@Composable
private fun People(people: List<WidgetPerson>, metrics: WidgetMetrics, modifier: GlanceModifier) {
    Column(modifier) {
        if (people.isEmpty()) {
            Text(
                text = string(R.string.widget_nothing_open),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = metrics.labelSize),
            )
        }
        people.take(metrics.people).forEachIndexed { index, person ->
            if (index > 0) Spacer(GlanceModifier.defaultWeight())
            PersonRow(person, metrics)
        }
        // Weniger Personen als Platz: oben ausrichten statt über die Höhe verteilen.
        if (people.size < metrics.people) Spacer(GlanceModifier.defaultWeight())
    }
}

@Composable
private fun PersonRow(person: WidgetPerson, metrics: WidgetMetrics) {
    Column(GlanceModifier.fillMaxWidth()) {
        Text(
            text = person.name,
            style = TextStyle(
                color = GlanceTheme.colors.onBackground,
                fontSize = metrics.nameSize,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
        if (metrics.stacked) {
            Amount(person.balance, metrics)
            Direction(person.balance, metrics)
        } else {
            Row {
                Amount(person.balance, metrics)
                Spacer(GlanceModifier.width(4.dp))
                Direction(person.balance, metrics)
            }
        }
    }
}

@Composable
private fun Amount(balance: Money, metrics: WidgetMetrics) {
    val amount = balance.abs().format()
    Text(
        text = amount,
        style = TextStyle(
            color = if (balance.isPositive) incomingText else outgoingText,
            fontSize = metrics.balanceSize(amount),
            fontWeight = FontWeight.Bold,
        ),
        maxLines = 1,
    )
}

@Composable
private fun Direction(balance: Money, metrics: WidgetMetrics) {
    Text(
        text = string(direction(balance)),
        style = TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = metrics.balanceSize(balance.abs().format()),
        ),
        maxLines = 1,
    )
}

/** Die Richtung steht immer als Wort da, nie nur als Farbe. */
private fun direction(balance: Money): Int =
    if (balance.isPositive) R.string.components_incoming else R.string.components_outgoing

@Composable
private fun string(id: Int): String = LocalContext.current.getString(id)
