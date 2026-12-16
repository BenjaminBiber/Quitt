package io.github.benjaminbiber.quitt.feature.standing

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import io.github.benjaminbiber.quitt.standing.PendingOccurrence
import java.time.Instant
import java.time.LocalDate

/**
 * Erfundene Daueraufträge der Bildvorlage „Daueraufträge“ (heute = 16.12.2026): Netflix (Jonas, 4,49 €),
 * Handyvertrag (Lena, 12,00 €), Garage (Tom, −10,00 € am Monatsletzten), Vereinsbeitrag (Anna, 60,00 €
 * im Jahr) und „Sprit zur Arbeit“ (Tom, 15,00 €, vorher fragen, heute fällig). Monatssumme + 11,49 €.
 */
object StandingSamples {
    val today: LocalDate = Fixtures.today

    /** Was in einen Auftrag gehört, ohne IDs. */
    data class Sample(
        val person: String,
        val cents: Long,
        val title: String,
        val category: Category,
        val recurrence: Recurrence,
        val mode: BookingMode = BookingMode.AUTOMATIC,
    )

    val mockup: List<Sample> = listOf(
        Sample("Jonas Seidl", 4_49, "Netflix", Category.SUBSCRIPTION, monthly(2026, 1, 1)),
        Sample("Lena Maurer", 12_00, "Handyvertrag", Category.SUBSCRIPTION, monthly(2026, 1, 15)),
        // Die Garage ist neu gemietet: erster Termin Ende Januar, wie in der Bildvorlage.
        Sample("Tom Kern", -10_00, "Garage", Category.HOME, monthly(2027, 1, 31)),
        Sample(
            "Anna Roth",
            60_00,
            "Vereinsbeitrag",
            Category.LEISURE,
            Recurrence(LocalDate.of(2026, 3, 3), Frequency.YEARLY),
        ),
        Sample("Tom Kern", 15_00, "Sprit zur Arbeit", Category.TRAVEL, monthly(2026, 12, 16), BookingMode.ASK),
    )

    /** Legt die Personen und Aufträge an; die Wassermarke steht auf gestern, nur „Sprit“ wartet. */
    suspend fun insert(persons: PersonRepository, orders: StandingOrderRepository): Map<String, StandingOrderId> {
        val ids = mutableMapOf<String, PersonId>()
        return mockup.associate { sample ->
            val person = ids.getOrPut(sample.person) { persons.create(sample.person) }
            val id = orders.add(
                NewStandingOrder(
                    person,
                    Money(sample.cents),
                    sample.title,
                    sample.category,
                    sample.recurrence,
                    sample.mode,
                ),
            )
            if (sample.mode == BookingMode.AUTOMATIC) orders.skip(id, today.minusDays(1))
            sample.title to id
        }
    }

    /** Dieselben Daten ohne Datenbank, für Bilder. */
    fun people(): List<Person> = mockup.map { it.person }.distinct().mapIndexed { index, name ->
        Person(PersonId(index + 1L), name, null, null, null, false, Instant.EPOCH)
    }

    fun orders(): List<StandingOrder> {
        val people = people().associateBy { it.name }
        return mockup.mapIndexed { index, sample ->
            StandingOrder(
                id = StandingOrderId(index + 1L),
                personId = people.getValue(sample.person).id,
                amount = Money(sample.cents),
                title = sample.title,
                category = sample.category,
                recurrence = sample.recurrence,
                mode = sample.mode,
                paused = false,
                processedUntil = if (sample.mode == BookingMode.AUTOMATIC) today.minusDays(1) else null,
                createdAt = Instant.EPOCH,
            )
        }
    }

    fun pending(orders: List<StandingOrder> = orders(), more: Int = 0): List<PendingOccurrence> {
        val tom = people().single { it.name == "Tom Kern" }
        return listOf(PendingOccurrence(orders.single { it.title == "Sprit zur Arbeit" }, tom, today, more))
    }

    /** Die Seite wie in der Bildvorlage. */
    fun mockupState(): StandingOrdersState = StandingOrdersViewModel.buildState(orders(), people(), pending(), today)

    /** Alle Abschnitte: dazu ein pausierter und ein beendeter Auftrag, zwei weitere Termine warten. */
    fun allSectionsState(): StandingOrdersState {
        val base = orders()
        val extra = listOf(
            base[1].copy(id = StandingOrderId(20), title = "Fitnessstudio", paused = true, amount = Money(25_00)),
            base[0].copy(
                id = StandingOrderId(21),
                title = "Zeitschrift",
                amount = Money(3_90),
                recurrence = Recurrence(
                    LocalDate.of(2026, 1, 10),
                    Frequency.MONTHLY,
                    end = RecurrenceEnd.On(LocalDate.of(2026, 10, 31)),
                ),
            ),
        )
        val all = base + extra
        return StandingOrdersViewModel.buildState(all, people(), pending(all, more = 2), today)
    }

    private fun monthly(year: Int, month: Int, day: Int) = Recurrence(LocalDate.of(year, month, day), Frequency.MONTHLY)
}
