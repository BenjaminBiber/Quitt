package io.github.benjaminbiber.quitt.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.core.insights.InsightsCalculator
import io.github.benjaminbiber.quitt.core.insights.InsightsEntry
import io.github.benjaminbiber.quitt.core.insights.InsightsPeriod
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModel(
    private val persons: PersonRepository,
    private val entries: EntryRepository,
    private val clock: Clock,
) : ViewModel() {
    private val period = MutableStateFlow(InsightsPeriod.SIX_MONTHS)
    private val selectedMonth = MutableStateFlow<YearMonth?>(null)

    val state: StateFlow<InsightsState> = period
        .flatMapLatest(::observe)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), InsightsState.Loading)

    /** Ein anderer Zeitraum beginnt ohne gewählten Monat. */
    fun selectPeriod(value: InsightsPeriod) {
        if (value == period.value) return
        selectedMonth.value = null
        period.value = value
    }

    /** Wählt den Monat; noch einmal derselbe hebt die Auswahl auf. */
    fun toggleMonth(month: YearMonth) {
        selectedMonth.update { if (it == month) null else month }
    }

    private fun observe(period: InsightsPeriod): Flow<InsightsState> {
        val today = LocalDate.now(clock)
        val months = period.months(YearMonth.from(today))
        return combine(
            entries.observeBetween(months.first().atDay(1), months.last().atEndOfMonth()),
            persons.observeAll(),
            selectedMonth,
        ) { items, people, selected -> buildState(items, people, period, selected, today) }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val MAX_OPEN = 3

        internal fun buildState(
            entries: List<Entry>,
            people: List<PersonBalance>,
            period: InsightsPeriod,
            selectedMonth: YearMonth?,
            today: LocalDate,
        ): InsightsState {
            if (entries.isEmpty() && people.all { it.entryCount == 0 }) return InsightsState.Empty
            val months = period.months(YearMonth.from(today))
            val selected = selectedMonth?.takeIf { it in months }
            return InsightsState.Content(
                period = period,
                selectedMonth = selected,
                insights = InsightsCalculator.calculate(
                    entries.map { InsightsEntry(it.kind, it.amount, it.category, it.date) },
                    months,
                    selected,
                ),
                open = people.filterNot { it.balance.isZero }.sortedByDescending { it.balance.abs() }.take(MAX_OPEN),
                today = today,
            )
        }
    }
}
