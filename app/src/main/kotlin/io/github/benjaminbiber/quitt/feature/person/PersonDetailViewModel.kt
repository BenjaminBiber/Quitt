package io.github.benjaminbiber.quitt.feature.person

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.LoanRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Saldo, Daueraufträge, Ausgeliehenes und Verlauf einer Person; löschen und zurückmelden mit „Rückgängig“,
 * umbenennen, archivieren.
 */
@HiltViewModel
class PersonDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val persons: PersonRepository,
    private val entries: EntryRepository,
    standingOrders: StandingOrderRepository,
    private val loans: LoanRepository,
    private val clock: Clock,
) : ViewModel() {
    private val personId = PersonId(checkNotNull(savedState.get<Long>(PERSON_ID)) { "personId fehlt" })

    private val deletedPerson = MutableStateFlow(false)

    val state: StateFlow<PersonDetailState> = combine(
        persons.observe(personId),
        entries.observeForPerson(personId),
        standingOrders.observeForPerson(personId),
        loans.observeForPerson(personId),
        deletedPerson,
    ) { person, list, orders, things, deleted ->
        if (person == null || deleted) {
            PersonDetailState.Gone
        } else {
            val (returned, open) = things.partition { it.isReturned }
            PersonDetailState.Loaded(
                person = person,
                standingOrders = orders.sortedBy { it.title },
                months = MonthGroup.of(list),
                today = LocalDate.now(clock),
                openLoans = open.sortedWith(Loan.byDue),
                returnedLoans = returned.sortedWith(LAST_RETURNED_FIRST),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), PersonDetailState.Loading)

    private val _lastDeleted = MutableStateFlow<Entry?>(null)

    /** Zuletzt gelöschte Buchung, solange „Rückgängig“ angeboten wird. */
    val lastDeleted: StateFlow<Entry?> = _lastDeleted.asStateFlow()

    fun deleteEntry(id: EntryId) {
        viewModelScope.launch { entries.delete(id)?.let { _lastDeleted.value = it } }
    }

    /** Stellt die zuletzt gelöschte Buchung unverändert wieder her. */
    fun undoDelete() {
        val entry = _lastDeleted.value ?: return
        _lastDeleted.value = null
        viewModelScope.launch { entries.restore(entry) }
    }

    /** Snackbar ist verschwunden, ohne dass „Rückgängig“ gewählt wurde. */
    fun dismissUndo() {
        _lastDeleted.value = null
    }

    private val _lastReturned = MutableStateFlow<Loan?>(null)

    /** Zuletzt als zurück gemeldete Leihe, solange „Rückgängig“ angeboten wird. */
    val lastReturned: StateFlow<Loan?> = _lastReturned.asStateFlow()

    /** Heute zurückgekommen bzw. zurückgegeben. */
    fun returnLoan(id: LoanId) {
        viewModelScope.launch {
            val loan = loans.get(id) ?: return@launch
            loans.markReturned(id, LocalDate.now(clock))
            _lastReturned.value = loan
        }
    }

    /** Die zuletzt zurückgemeldete Leihe ist wieder offen. */
    fun undoReturn() {
        val loan = _lastReturned.value ?: return
        _lastReturned.value = null
        viewModelScope.launch { loans.markReturned(loan.id, loan.returnedOn) }
    }

    fun dismissReturnUndo() {
        _lastReturned.value = null
    }

    /** Ab jetzt gilt dieser Name, auch wenn die Person mit einem Kontakt verknüpft ist. */
    fun rename(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val person = persons.observe(personId).first()?.person ?: return@launch
            if (trimmed != person.name) persons.update(person.copy(name = trimmed, nameEdited = true))
        }
    }

    /** Archivieren bzw. wiederherstellen. */
    fun toggleArchived() {
        viewModelScope.launch {
            val person = persons.observe(personId).first()?.person ?: return@launch
            persons.update(person.copy(archived = !person.archived))
        }
    }

    fun deletePerson() {
        viewModelScope.launch {
            persons.delete(personId)
            deletedPerson.value = true
        }
    }

    private companion object {
        /** Name des Arguments in `Route.PersonDetail`. */
        const val PERSON_ID = "personId"
        const val STOP_TIMEOUT = 5_000L
        val LAST_RETURNED_FIRST: Comparator<Loan> =
            compareByDescending<Loan> { it.returnedOn }.thenByDescending { it.id.value }
    }
}
