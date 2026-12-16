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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Bucht eine Rückzahlung über den vollen Saldo oder einen Teil davon. */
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
            persons.observe(personId).collect { if (!booking.get()) apply(it) }
        }
    }

    fun selectPartial(partial: Boolean) = edit { it.copy(partial = partial) }

    fun press(key: AmountKey) = edit { it.copy(amount = it.amount.press(key)) }

    fun type(amount: AmountInput) = edit { it.copy(amount = amount) }

    /** Wählt die Zahlungsart; noch einmal antippen nimmt sie wieder weg. */
    fun toggleMethod(method: SettleMethod) = edit { it.copy(method = if (it.method == method) null else method) }

    fun selectDate(date: LocalDate) = edit { it.copy(date = minOf(date, it.today)) }

    /**
     * Bucht die Rückzahlung. Der Saldo wird unmittelbar davor noch einmal gelesen: Hat er sich geändert,
     * wird nichts gebucht, sondern der Betrag angepasst und darauf hingewiesen.
     */
    fun book(title: String) {
        val input = _state.value as? SettleState.Input ?: return
        if (!input.canBook || !booking.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val current = persons.observe(personId).first()
                if (current?.balance != input.balance) {
                    apply(current)
                    return@launch
                }
                entries.add(listOf(input.toEntry(title)))
                _state.value = if (input.settles) SettleState.Settled(input) else SettleState.Closed(input)
            } finally {
                booking.set(false)
            }
        }
    }

    private fun SettleState.Input.toEntry(title: String) = NewEntry(
        personId = personId,
        kind = EntryKind.REPAYMENT,
        amount = Settlement.entryAmount(balance, paid),
        title = title,
        category = Category.OTHER,
        date = date,
        split = null,
        standingOrderId = null,
        occurrenceDate = null,
    )

    private fun apply(person: PersonBalance?) = _state.update { old ->
        when (old) {
            is SettleState.Closed, is SettleState.Settled -> old
            SettleState.Loading ->
                if (person == null || person.balance.isZero) {
                    SettleState.Closed()
                } else {
                    SettleState.Input(person.person.name, person.balance, LocalDate.now(clock))
                }
            is SettleState.Input ->
                if (person == null || person.balance.isZero) {
                    SettleState.Closed(old)
                } else {
                    old.copy(name = person.person.name).withBalance(person.balance)
                }
        }
    }

    /** Ändert die Eingabe, außer es wird gerade gebucht. Der Hinweis auf den neuen Saldo ist damit gelesen. */
    private fun edit(change: (SettleState.Input) -> SettleState.Input) {
        if (booking.get()) return
        _state.update { if (it is SettleState.Input) change(it).copy(balanceChanged = false) else it }
    }

    private companion object {
        /** Name des Arguments in `Route.Settle`. */
        const val PERSON_ID = "personId"
    }
}
