package io.github.benjaminbiber.quitt.demo

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.NewEntry
import io.github.benjaminbiber.quitt.data.model.NewLoan
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.NewPurchaseItem
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.SplitInfo
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.LoanRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.PurchaseRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import java.time.Clock
import java.time.LocalDate
import java.time.MonthDay
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Personen und Beträge der Bildvorlage, alle erfunden: Lena 96,40 €, Jonas 91,30 €, Tom −39,50 €, Anna ist quitt.
 * Dazu Ausgeliehenes ohne Fotos: Lena hat die Bohrmaschine, das Zelt ist überfällig, Toms Buch habe ich,
 * und drei Anschaffungen, die noch niemand mitträgt.
 * Die Daten richten sich nach heute. Gibt es schon jemanden oder eine Anschaffung in der App, ändert sich nichts.
 */
class DemoData @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val persons: PersonRepository,
    private val entries: EntryRepository,
    private val orders: StandingOrderRepository,
    private val processor: StandingOrderProcessor,
    private val loans: LoanRepository,
    private val purchases: PurchaseRepository,
    private val clock: Clock,
) : DemoDataLoader {
    override suspend fun load(): String {
        if (persons.observeAll(includeArchived = true).first().isNotEmpty() ||
            purchases.observeAll().first().isNotEmpty()
        ) {
            return context.getString(R.string.demo_not_empty)
        }
        val today = LocalDate.now(clock)
        val lena = persons.create("Lena Maurer")
        val jonas = persons.create("Jonas Seidl")
        val tom = persons.create("Tom Kern")
        val anna = persons.create("Anna Roth")
        val cabin = SplitInfo("demo-huette", Money.of(249, 60), partyCount = 4)
        entries.add(
            listOf(
                expense(lena, Money.of(42), "Festivalticket", Category.LEISURE, today.minusDays(19)),
                repayment(lena, Money.of(-20), today.minusDays(13)),
                expense(lena, Money.of(62, 40), "Hüttenwochenende", Category.TRAVEL, today.minusDays(4), cabin),
                expense(jonas, Money.of(86, 81), "Pizzaabend", Category.FOOD, today.minusDays(26)),
                expense(tom, Money.of(-39, 50), "Konzertkarte", Category.LEISURE, today.minusDays(18)),
                expense(anna, Money.of(24), "Geburtstagsgeschenk", Category.GIFT, today.minusDays(30)),
                repayment(anna, Money.of(-24), today.minusDays(9)),
            ),
        )
        val firstOfMonth = today.withDayOfMonth(1)
        val endOfMonth = generateSequence(today.plusDays(1)) { it.plusDays(1) }.first { it.dayOfMonth == 31 }
        val club = MonthDay.of(3, 3).atYear(today.year).let { if (it > today) it else it.plusYears(1) }
        orders.add(order(lena, Money.of(12), "Handyvertrag", Category.SUBSCRIPTION, today.minusDays(1)))
        orders.add(order(jonas, Money.of(4, 49), "Netflix", Category.SUBSCRIPTION, firstOfMonth))
        orders.add(order(tom, Money.of(-10), "Garage", Category.HOME, endOfMonth))
        orders.add(order(anna, Money.of(60), "Vereinsbeitrag", Category.LEISURE, club, Frequency.YEARLY))
        orders.add(
            order(tom, Money.of(15), "Sprit zur Arbeit", Category.TRAVEL, today).copy(mode = BookingMode.ASK),
        )
        loans.add(
            NewLoan(lena, LoanDirection.LENT, "Bohrmaschine", "Regal aufhängen", null, today.minusDays(5), null),
        )
        loans.add(
            NewLoan(jonas, LoanDirection.LENT, "Zelt", "Festival", null, today.minusDays(24), today.minusDays(3)),
        )
        loans.add(
            NewLoan(tom, LoanDirection.BORROWED, "Roman", "", null, today.minusDays(10), today.plusDays(18)),
        )
        val returned = loans.add(
            NewLoan(anna, LoanDirection.LENT, "Beamer", "Filmabend", null, today.minusDays(40), null),
        )
        loans.markReturned(returned, today.minusDays(33))
        purchases.add(NewPurchase(Money.of(129), "Drucker", Category.HOME, today.minusDays(1)))
        purchases.add(NewPurchase(Money.of(34, 90), "Grillkohle", Category.GROCERIES, today.minusDays(6)))
        val raclette = purchases.add(NewPurchase(Money.ZERO, "Raclette-Abend", Category.FOOD, today))
        purchases.addItem(raclette, NewPurchaseItem(Money.of(28, 50), "Käse", today.minusDays(2)))
        purchases.addItem(raclette, NewPurchaseItem(Money.of(19, 70), "Getränke", today))
        // Bucht Handyvertrag und Netflix, „Sprit zur Arbeit“ wartet auf eine Antwort.
        processor.run()
        return context.getString(R.string.demo_loaded)
    }

    private fun expense(
        person: PersonId,
        amount: Money,
        title: String,
        category: Category,
        date: LocalDate,
        split: SplitInfo? = null,
    ) = NewEntry(person, EntryKind.EXPENSE, amount, title, category, date, split, null, null)

    private fun repayment(person: PersonId, amount: Money, date: LocalDate) =
        NewEntry(person, EntryKind.REPAYMENT, amount, "Rückzahlung", Category.OTHER, date, null, null, null)

    private fun order(
        person: PersonId,
        amount: Money,
        title: String,
        category: Category,
        start: LocalDate,
        frequency: Frequency = Frequency.MONTHLY,
    ) = NewStandingOrder(person, amount, title, category, Recurrence(start, frequency), BookingMode.AUTOMATIC)
}
