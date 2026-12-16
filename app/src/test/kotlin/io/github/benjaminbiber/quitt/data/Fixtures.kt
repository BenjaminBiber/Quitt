package io.github.benjaminbiber.quitt.data

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.NewEntry
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.SplitInfo
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Erfundene Personen und Buchungen der Bildvorlage: Lena 96,40 €, Jonas 91,30 €, Tom −39,50 €.
 * „Heute“ ist Mittwoch, der 16. Dezember 2026.
 */
object Fixtures {
    val zone: ZoneId = ZoneId.of("Europe/Berlin")
    val today: LocalDate = LocalDate.of(2026, 12, 16)
    val clock: Clock = Clock.fixed(today.atTime(LocalTime.of(10, 0)).atZone(zone).toInstant(), zone)

    /** IDs der eingefügten Personen. */
    data class People(val lena: PersonId, val jonas: PersonId, val tom: PersonId)

    suspend fun insertMockup(persons: PersonRepository, entries: EntryRepository): People {
        val people = People(
            lena = persons.create("Lena Maurer"),
            jonas = persons.create("Jonas Seidl"),
            tom = persons.create("Tom Kern"),
        )
        entries.add(
            listOf(
                entry(people.lena, 42_00, "Festivalticket", Category.LEISURE, day(11, 27)),
                entry(people.lena, -20_00, "Rückzahlung", Category.OTHER, day(12, 3), EntryKind.REPAYMENT),
                entry(
                    people.lena,
                    62_40,
                    "Hüttenwochenende",
                    Category.TRAVEL,
                    day(12, 12),
                    split = SplitInfo("huette", Money(249_60), 4),
                ),
                entry(people.lena, 12_00, "Handyvertrag", Category.SUBSCRIPTION, day(12, 15)),
                entry(people.jonas, 86_81, "Pizzaabend", Category.FOOD, day(11, 20)),
                entry(people.jonas, 4_49, "Netflix", Category.SUBSCRIPTION, day(12, 1)),
                entry(people.tom, -39_50, "Konzertkarte", Category.LEISURE, day(11, 28)),
            ),
        )
        return people
    }

    fun entry(
        person: PersonId,
        cents: Long,
        title: String,
        category: Category,
        date: LocalDate,
        kind: EntryKind = EntryKind.EXPENSE,
        split: SplitInfo? = null,
    ): NewEntry = NewEntry(
        personId = person,
        kind = kind,
        amount = Money(cents),
        title = title,
        category = category,
        date = date,
        split = split,
        standingOrderId = null,
        occurrenceDate = null,
    )

    private fun day(month: Int, dayOfMonth: Int): LocalDate = LocalDate.of(2026, month, dayOfMonth)
}
