package io.github.benjaminbiber.quitt.feature.insights

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.insights.Insights
import io.github.benjaminbiber.quitt.core.insights.InsightsPeriod
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.components.PersonBalanceRow
import io.github.benjaminbiber.quitt.ui.components.QuittChip
import io.github.benjaminbiber.quitt.ui.components.RollingAmount
import io.github.benjaminbiber.quitt.ui.components.SectionLabel
import io.github.benjaminbiber.quitt.ui.components.displayText
import io.github.benjaminbiber.quitt.ui.components.rememberAnimationsEnabled
import io.github.benjaminbiber.quitt.ui.components.spokenAmount
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun InsightsPage(
    state: InsightsState.Content,
    onPeriod: (InsightsPeriod) -> Unit,
    onMonth: (YearMonth) -> Unit,
    onPerson: (PersonId) -> Unit,
) {
    val growth = rememberGrowth()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        PeriodChips(state.period, onPeriod)
        Totals(state.insights, state.selectedMonth)
        MonthBars(state.insights.months, state.selectedMonth, onMonth, growth = { growth.value })
        SectionLabel(stringResource(R.string.insights_categories))
        if (state.insights.categories.isEmpty()) {
            Text(
                text = stringResource(R.string.insights_categories_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        } else {
            CategoryBars(state.insights.categories, growth = { growth.value })
        }
        if (state.open.isNotEmpty()) {
            SectionLabel(stringResource(R.string.insights_open))
            state.open.forEach { person ->
                PersonBalanceRow(person, state.today, onClick = { onPerson(person.person.id) })
            }
        }
    }
}

@Composable
private fun PeriodChips(period: InsightsPeriod, onPeriod: (InsightsPeriod) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        InsightsPeriod.entries.forEach { option ->
            QuittChip(stringResource(option.label), selected = option == period, onClick = { onPeriod(option) })
        }
    }
}

private val InsightsPeriod.label: Int
    get() = when (this) {
        InsightsPeriod.SIX_MONTHS -> R.string.insights_period_six_months
        InsightsPeriod.TWELVE_MONTHS -> R.string.insights_period_twelve_months
        InsightsPeriod.THIS_YEAR -> R.string.insights_period_this_year
    }

/** Große Zahl, darunter worauf sie sich bezieht und was davon schon zurückkam. */
@Composable
private fun Totals(insights: Insights, selectedMonth: YearMonth?) {
    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp)) {
        RollingAmount(insights.spent, style = MaterialTheme.typography.displayMedium)
        Text(
            text = if (selectedMonth == null) {
                stringResource(R.string.insights_spent)
            } else {
                stringResource(R.string.insights_spent_in_month, selectedMonth.format(MONTH_AND_YEAR))
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val repaid = if (insights.repaid > insights.spent) R.string.insights_repaid else R.string.insights_repaid_of
        val spoken = stringResource(repaid, spokenAmount(insights.repaid, signed = false))
        Text(
            text = stringResource(repaid, insights.repaid.displayText(signed = false)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { contentDescription = spoken },
        )
    }
}

private val MONTH_AND_YEAR = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMANY)

/** Läuft beim ersten Anzeigen einmal von 0 auf 1, danach bleibt es bei 1. */
@Composable
private fun rememberGrowth(): State<Float> {
    var shown by rememberSaveable { mutableStateOf(false) }
    val animate = rememberAnimationsEnabled()
    LaunchedEffect(Unit) { shown = true }
    return animateFloatAsState(if (shown || !animate) 1f else 0f, tween(GROWTH_MILLIS), label = "growth")
}

private const val GROWTH_MILLIS = 300
