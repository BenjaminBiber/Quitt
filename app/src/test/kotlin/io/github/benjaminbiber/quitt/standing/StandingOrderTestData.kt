package io.github.benjaminbiber.quitt.standing

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomStandingOrderRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import java.time.Clock
import java.time.LocalDate

/** Repositories über einer Test-Datenbank und ein erfundener Dauerauftrag: Tom Kern, Sprit zur Arbeit, 15,00 €. */
class StandingOrderTestData(db: QuittDatabase, clock: Clock) {
    val persons: PersonRepository = RoomPersonRepository(db, clock)
    val entries: EntryRepository = RoomEntryRepository(db, clock)
    val orders: StandingOrderRepository = RoomStandingOrderRepository(db, clock)
    val processor = StandingOrderProcessor(orders, persons, clock)

    suspend fun tom(): PersonId = persons.create("Tom Kern")

    suspend fun addFuel(
        person: PersonId,
        start: LocalDate,
        mode: BookingMode = BookingMode.AUTOMATIC,
        frequency: Frequency = Frequency.MONTHLY,
        end: RecurrenceEnd = RecurrenceEnd.Never,
        title: String = "Sprit zur Arbeit",
        cents: Long = 15_00,
    ): StandingOrderId = orders.add(
        NewStandingOrder(
            personId = person,
            amount = Money(cents),
            title = title,
            category = Category.TRAVEL,
            recurrence = Recurrence(start, frequency, end = end),
            mode = mode,
        ),
    )
}
