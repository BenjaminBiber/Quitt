package io.github.benjaminbiber.quitt.feature.settle

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.ledger.Settlement
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.NewEntry
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import java.time.Clock
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Bucht eine Rückzahlung über den vollen Saldo oder einen Teil davon, auf Wunsch auch für andere mit. */
@HiltViewModel
class SettleViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val persons: PersonRepository,
    private val entries: EntryRepository,
    private val clock: Clock,
) : ViewModel() {
    private val personId = PersonId(checkNotNull(savedState.get<Long>(PERSON_ID)) { "personId fehlt" })

    private val _state = MutableStateFlow<SettleState>(SettleState.Loading)
    val state: StateFlow<SettleState> = _state.asStateFlow()

    /** Während des Buchens ändert die eigene Buchung den Saldo; das ist kein Hinweis wert. */
    private val booking = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            combine(persons.observe(personId), persons.observeAll(), ::Pair)
                .collect { (person, all) -> if (!booking.get()) apply(person, all) }
        }
    }

    fun selectPartial(partial: Boolean) = edit { it.copy(partial = partial) }

    fun press(key: AmountKey) = edit { it.copy(amount = it.amount.press(key)) }

    fun type(amount: AmountInput) = edit { it.copy(amount = amount) }

    /** Wählt die Zahlungsart; noch einmal antippen nimmt sie wieder weg. */
    fun toggleMethod(method: SettleMethod) = edit { it.copy(method = if (it.method == method) null else method) }

    fun selectDate(date: LocalDate) = edit { it.copy(date = minOf(date, it.today)) }

    /** Nimmt jemanden dazu, zunächst mit dem ganzen Saldo, oder wieder heraus. */
    fun toggleOther(id: PersonId) = edit { input ->
        input.changeOther(id) { it.copy(selected = !it.selected, amount = AmountInput()) }
    }

    fun typeOther(id: PersonId, text: String) = edit { input ->
        input.changeOther(id) { it.copy(amount = AmountInput.typed(text)) }
    }

    /**
     * Bucht die Rückzahlung, für andere unter [titleForOthers], alles in einer Transaktion. Die Salden werden
     * unmittelbar davor noch einmal gelesen: Hat sich einer geändert, wird nichts gebucht, sondern der Betrag
     * angepasst und darauf hingewiesen.
     */
    fun book(title: String, titleForOthers: String) {
        val input = _state.value as? SettleState.Input ?: return
        if (!input.canBook || !booking.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val current = persons.observe(personId).first()
                val all = persons.observeAll().first()
                val balances = all.associate { it.person.id to it.balance }
                if (current?.balance != input.balance || input.others.any { balances[it.id] != it.balance }) {
                    apply(current, all)
                    return@launch
                }
                val own = repayment(personId, input.balance, input.paid, title, input.date)
                val others = input.others.map { repayment(it.id, it.balance, it.paid, titleForOthers, input.date) }
                entries.add(listOf(own) + others)
                _state.value = if (input.settles) SettleState.Settled(input) else SettleState.Closed(input)
            } finally {
                booking.set(false)
            }
        }
    }

    private fun repayment(id: PersonId, balance: Money, paid: Money, title: String, date: LocalDate) = NewEntry(
        personId = id,
        kind = EntryKind.REPAYMENT,
        amount = Settlement.entryAmount(balance, paid),
        title = title,
        category = Category.OTHER,
        date = date,
        split = null,
        standingOrderId = null,
        occurrenceDate = null,
    )

    private fun apply(person: PersonBalance?, all: List<PersonBalance>) = _state.update { old ->
        val others = all.filter { it.person.id != personId }
        when (old) {
            is SettleState.Closed, is SettleState.Settled -> old
            SettleState.Loading ->
                if (person == null || person.balance.isZero) {
                    SettleState.Closed()
                } else {
                    SettleState.Input(person.person.name, person.balance, LocalDate.now(clock)).withPeople(others)
                }
            is SettleState.Input ->
                if (person == null || person.balance.isZero) {
                    SettleState.Closed(old)
                } else {
                    old.copy(name = person.person.name).withBalance(person.balance).withPeople(others)
                }
        }
    }

    /** Ändert die Eingabe, außer es wird gerade gebucht. Hinweise auf neue Salden sind damit gelesen. */
    private fun edit(change: (SettleState.Input) -> SettleState.Input) {
        if (booking.get()) return
        _state.update { old ->
            if (old is SettleState.Input) change(old).copy(balanceChanged = false, othersChanged = false) else old
        }
    }

    private companion object {
        /** Name des Arguments in `Route.Settle`. */
        const val PERSON_ID = "personId"
    }
}
