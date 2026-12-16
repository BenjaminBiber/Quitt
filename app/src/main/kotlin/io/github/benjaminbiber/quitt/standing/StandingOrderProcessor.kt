package io.github.benjaminbiber.quitt.standing

import android.util.Log
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Holt fällige Termine nach (FR-32). Jeder Termin wird höchstens einmal gebucht: Läufe im selben Prozess
 * warten aufeinander, und [StandingOrderRepository.book] prüft die Wassermarke in einer Transaktion.
 */
@Singleton
class StandingOrderProcessor @Inject constructor(
    private val orders: StandingOrderRepository,
    private val persons: PersonRepository,
    private val clock: Clock,
) {
    private val mutex = Mutex()

    /**
     * Bucht alle fälligen AUTOMATIC-Termine und liefert die offenen ASK-Termine (je Auftrag den ältesten).
     *
     * [before] läuft vorher unter derselben Sperre. Das Wiederherstellen tauscht darin alle Daten aus, sonst könnte
     * ein laufender Durchgang Termine eines alten Auftrags auf einen neuen mit gleicher ID buchen.
     */
    suspend fun run(before: suspend () -> Unit = {}): List<PendingOccurrence> = mutex.withLock {
        before()
        val today = LocalDate.now(clock)
        val pending = mutableListOf<PendingOccurrence>()
        for (order in orders.observeAll().first()) {
            if (order.paused) continue
            try {
                when (order.mode) {
                    BookingMode.AUTOMATIC -> bookDue(order, today)
                    BookingMode.ASK -> {
                        val person = persons.observe(order.personId).first()?.person ?: continue
                        pendingOccurrence(order, person, today)?.let(pending::add)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Ein kaputter Auftrag hält die anderen nicht auf; beim nächsten Lauf kommt er wieder dran.
                Log.w(TAG, "Dauerauftrag ${order.id.value} nicht verarbeitet", e)
            }
        }
        pending
    }

    /** Offene ASK-Termine; rechnet bei jeder Änderung und um Mitternacht neu. */
    fun observePending(): Flow<List<PendingOccurrence>> =
        combine(orders.observeAll(), persons.observeAll(includeArchived = true), today()) { all, people, today ->
            val byId = people.associate { it.person.id to it.person }
            all.filter { it.mode == BookingMode.ASK && !it.paused }
                .mapNotNull { order -> byId[order.personId]?.let { pendingOccurrence(order, it, today) } }
        }.distinctUntilChanged()

    private suspend fun bookDue(order: StandingOrder, today: LocalDate) {
        // Das Datum der Buchung ist der Termin; null heißt schon erledigt, etwa durch einen parallelen Lauf.
        for (occurrence in order.recurrence.dueBetween(order.processedUntil, today)) {
            orders.book(order.id, occurrence)
        }
    }

    private fun today(): Flow<LocalDate> = flow {
        while (true) {
            val now = ZonedDateTime.now(clock)
            emit(now.toLocalDate())
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(clock.zone)
            delay(Duration.between(now, midnight).toMillis().coerceAtLeast(MIN_TICK_MS))
        }
    }.distinctUntilChanged()

    private companion object {
        const val TAG = "StandingOrders"
        const val MIN_TICK_MS = 1_000L

        fun pendingOccurrence(order: StandingOrder, person: Person, today: LocalDate): PendingOccurrence? {
            val due = order.recurrence.dueBetween(order.processedUntil, today)
            return due.firstOrNull()?.let { PendingOccurrence(order, person, it, due.size - 1) }
        }
    }
}
