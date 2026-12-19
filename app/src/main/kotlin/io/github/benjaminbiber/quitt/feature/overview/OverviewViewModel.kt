package io.github.benjaminbiber.quitt.feature.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.core.money.sum
import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.repo.LoanRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.settings.OverviewSort
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import java.text.Collator
import java.time.Clock
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OverviewViewModel(
    persons: PersonRepository,
    loans: LoanRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {
    val state: StateFlow<OverviewState> = combine(
        persons.observeAll(includeArchived = true),
        settings.settings.map { it.overviewSort }.distinctUntilChanged(),
        loans.observeOpen(),
    ) { people, sort, open -> buildState(people, sort, LocalDate.now(clock), open) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OverviewState.Loading)

    fun selectSort(sort: OverviewSort) {
        viewModelScope.launch { settings.update { it.copy(overviewSort = sort) } }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        internal fun buildState(
            people: List<PersonBalance>,
            sort: OverviewSort,
            today: LocalDate,
            loans: List<Loan> = emptyList(),
        ): OverviewState {
            if (people.isEmpty()) return OverviewState.Empty
            val names = people.associate { it.person.id to it.person.name }
            val (archived, active) = people.partition { it.person.archived }
            val incoming = active.map { it.balance }.filter { it.isPositive }.sum()
            val outgoing = -active.map { it.balance }.filter { it.isNegative }.sum()
            val (settled, open) = active.partition { it.balance.isZero }
            return OverviewState.Content(
                total = incoming - outgoing,
                incoming = incoming,
                outgoing = outgoing,
                open = open.sortedWith(comparator(sort)),
                settled = settled.sortedWith(byName()),
                archived = archived.sortedWith(byName()),
                sort = sort,
                today = today,
                loans = loans.sortedWith(Loan.byDue).mapNotNull { loan ->
                    names[loan.personId]?.let { OverviewLoan(loan, it) }
                },
            )
        }

        private fun byName(): Comparator<PersonBalance> {
            val collator = Collator.getInstance(Locale.GERMANY)
            return Comparator { a, b -> collator.compare(a.person.name, b.person.name) }
        }

        /** Betrag: größter Betrag zuerst, egal in welche Richtung. Letzte Buchung: neueste zuerst. */
        private fun comparator(sort: OverviewSort): Comparator<PersonBalance> = when (sort) {
            OverviewSort.AMOUNT -> compareByDescending<PersonBalance> { it.balance.abs() }.then(byName())
            OverviewSort.NAME -> byName()
            OverviewSort.RECENT ->
                compareByDescending<PersonBalance, LocalDate?>(nullsFirst()) { it.lastEntryDate }.then(byName())
        }
    }
}
