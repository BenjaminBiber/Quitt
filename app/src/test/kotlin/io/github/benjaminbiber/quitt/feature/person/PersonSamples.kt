package io.github.benjaminbiber.quitt.feature.person

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.SplitInfo
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import java.time.Instant
import java.time.LocalDate

/** Erfundene Daten der Bildvorlage „Person“: Lena Maurer mit 96,40 €. */
object PersonSamples {
    private val lena = PersonId(1)
    private val created = Instant.parse("2026-01-01T10:00:00Z")
    private val handy = StandingOrderId(1)

    private fun entry(
        id: Long,
        cents: Long,
        title: String,
        category: Category,
        date: LocalDate,
        kind: EntryKind = EntryKind.EXPENSE,
        split: SplitInfo? = null,
        order: StandingOrderId? = null,
    ) = Entry(EntryId(id), lena, kind, Money(cents), title, category, date, split, order, null, created)

    val entries = listOf(
        entry(1, 42_00, "Festivalticket", Category.LEISURE, LocalDate.of(2026, 11, 27)),
        entry(2, -20_00, "Rückzahlung", Category.OTHER, LocalDate.of(2026, 12, 3), EntryKind.REPAYMENT),
        entry(
            3,
            62_40,
            "Hüttenwochenende",
            Category.HOME,
            LocalDate.of(2026, 12, 12),
            split = SplitInfo("huette", Money(249_60), 4),
        ),
        entry(4, 12_00, "Handyvertrag", Category.SUBSCRIPTION, LocalDate.of(2026, 12, 15), order = handy),
    )

    val order = StandingOrder(
        id = handy,
        personId = lena,
        amount = Money(12_00),
        title = "Handyvertrag",
        category = Category.SUBSCRIPTION,
        recurrence = Recurrence(LocalDate.of(2026, 1, 15), Frequency.MONTHLY),
        mode = BookingMode.AUTOMATIC,
        paused = false,
        processedUntil = LocalDate.of(2026, 12, 15),
        createdAt = created,
    )

    fun state(balanceCents: Long = 96_40, name: String = "Lena Maurer") = PersonDetailState.Loaded(
        person = PersonBalance(
            person = Person(lena, name, null, null, null, archived = false, createdAt = created),
            balance = Money(balanceCents),
            entryCount = entries.size,
            lastEntryTitle = "Handyvertrag",
            lastEntryDate = LocalDate.of(2026, 12, 15),
        ),
        standingOrders = listOf(order),
        months = MonthGroup.of(entries),
        today = Fixtures.today,
    )
}
