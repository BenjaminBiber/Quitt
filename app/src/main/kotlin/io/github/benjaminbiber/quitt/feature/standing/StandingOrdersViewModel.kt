package io.github.benjaminbiber.quitt.feature.standing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.core.money.sum
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import io.github.benjaminbiber.quitt.standing.PendingOccurrence
import io.github.benjaminbiber.quitt.standing.StandingOrderActionHandler
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Liste der Daueraufträge mit Monatssumme und den Terminen, die auf eine Antwort warten (FR-31, FR-33). */
class StandingOrdersViewModel(
    orders: StandingOrderRepository,
    persons: PersonRepository,
    processor: StandingOrderProcessor,
    private val actions: StandingOrderActionHandler,
    private val clock: Clock,
) : ViewModel() {
    val state: StateFlow<StandingOrdersState> = combine(
        orders.observeAll(),
        persons.observeAll(includeArchived = true),
        processor.observePending(),
    ) { all, people, pending ->
        buildState(all, people.map { it.person }, pending, LocalDate.now(clock))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), StandingOrdersState.Loading)

    /** Wirkt genau auf diesen Termin; ein zweites Antippen ändert nichts mehr. */
    fun answer(occurrence: PendingOccurrence, book: Boolean) {
        viewModelScope.launch { actions.answer(occurrence.order.id, occurrence.date, book) }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        internal fun buildState(
            orders: List<StandingOrder>,
            people: List<Person>,
            pending: List<PendingOccurrence>,
            today: LocalDate,
        ): StandingOrdersState {
            if (orders.isEmpty()) return StandingOrdersState.Empty
            val names = people.associate { it.id to firstName(it.name) }
            val items = orders.map { order -> order to nextOccurrence(order, today) }
            val (ended, open) = items.partition { (_, next) -> next == null }
            val (paused, running) = open.partition { (order, _) -> order.paused }
            fun List<Pair<StandingOrder, LocalDate?>>.rows() = map { (order, next) ->
                StandingOrderItem(order, names.nameOf(order.personId), next ?: lastOrStart(order))
            }.sortedWith(compareBy<StandingOrderItem> { it.date }.thenBy { it.order.title })
            val automatic = running.filter { (order, _) -> order.mode == BookingMode.AUTOMATIC }
            return StandingOrdersState.Content(
                monthly = automatic.map { (order, _) -> order.recurrence.monthlyAmount(order.amount) }.sum(),
                pending = pending.sortedWith(compareBy<PendingOccurrence> { it.date }.thenBy { it.order.title }),
                automatic = automatic.rows(),
                ask = running.filter { (order, _) -> order.mode == BookingMode.ASK }.rows(),
                paused = paused.rows(),
                ended = ended.rows().reversed(),
                today = today,
            )
        }

        /**
         * Nächster Termin ab heute, der noch nicht erledigt ist; `null`, wenn der Auftrag ausgelaufen ist.
         * Bei „vorher fragen“ steht ein heutiger Termin schon unter „Wartet auf dich“, die Zeile nennt den danach.
         */
        internal fun nextOccurrence(order: StandingOrder, today: LocalDate): LocalDate? {
            val asksToday = order.mode == BookingMode.ASK && !order.paused
            val yesterday = if (asksToday) today else today.minusDays(1)
            val after = order.processedUntil?.let { maxOf(it, yesterday) } ?: yesterday
            return order.recurrence.nextAfter(after)
        }

        private fun lastOrStart(order: StandingOrder): LocalDate =
            order.recurrence.occurrences().lastOrNull() ?: order.recurrence.start

        private fun Map<PersonId, String>.nameOf(id: PersonId): String = this[id].orEmpty()

        internal fun firstName(name: String): String = name.trim().substringBefore(' ')
    }
}
