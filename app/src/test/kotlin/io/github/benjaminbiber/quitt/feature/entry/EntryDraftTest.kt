package io.github.benjaminbiber.quitt.feature.entry

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.NewEntry
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.SplitInfo
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceEndKind
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceInput
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Test

class EntryDraftTest {
    private val lena = PersonId(1)
    private val jonas = PersonId(2)
    private val today = LocalDate.of(2026, 12, 16)

    private fun draft(amount: String, first: PersonId? = null, second: PersonId? = null) =
        EntryDraft(date = today, amount = AmountInput(amount)).addPersons(listOfNotNull(first, second))

    private fun EntryDraft.entries(): List<NewEntry> = toEntries("gruppe") { it.name }

    @Test
    fun `Betrag plus Person reicht, gebucht wird der volle Betrag`() {
        val entry = draft("12,50", lena).entries().single()

        assertThat(entry.personId).isEqualTo(lena)
        assertThat(entry.kind).isEqualTo(EntryKind.EXPENSE)
        assertThat(entry.amount).isEqualTo(Money(12_50))
        assertThat(entry.title).isEqualTo("OTHER")
        assertThat(entry.category).isEqualTo(Category.OTHER)
        assertThat(entry.date).isEqualTo(today)
        assertThat(entry.split).isNull()
    }

    @Test
    fun `Wiederholen macht je Person einen automatischen Auftrag mit ihrem Anteil ab dem Buchungsdatum`() {
        val repeated = draft("30", lena, jonas).copy(
            date = today.minusDays(2),
            repeat = RecurrenceInput(start = today, interval = 2),
        )

        val orders = repeated.toStandingOrders { it.name }

        assertThat(orders.map { it.personId }).containsExactly(lena, jonas)
        assertThat(orders.map { it.amount }).containsExactly(Money(10_00), Money(10_00))
        assertThat(orders.map { it.recurrence.start }.distinct()).containsExactly(today.minusDays(2))
        assertThat(orders.map { it.recurrence.interval }.distinct()).containsExactly(2)
        assertThat(orders.map { it.mode }.distinct()).containsExactly(BookingMode.AUTOMATIC)
    }

    @Test
    fun `hat Lena bezahlt, schulde ich ihr den Auftrag`() {
        val order = draft("12", lena).withPayer(other = true).copy(payerShare = true, repeat = RecurrenceInput(today))
            .toStandingOrders { it.name }
            .single()

        assertThat(order.amount).isEqualTo(Money(-6_00))
    }

    @Test
    fun `Wiederholung mit Ende vor dem Buchungsdatum lässt sich nicht speichern`() {
        val repeated = draft("5", lena).copy(
            repeat = RecurrenceInput(start = today, end = RecurrenceEndKind.ON, endDate = today.minusDays(1)),
        )

        assertThat(repeated.problem).isEqualTo(EntryProblem.RepeatEndsBeforeStart)
    }

    @Test
    fun `ohne Person oder Betrag lässt sich nichts speichern`() {
        assertThat(draft("12,50").problem).isEqualTo(EntryProblem.NoPerson)
        assertThat(draft("", lena).problem).isEqualTo(EntryProblem.NoAmount)
        assertThat(draft("0,00", lena).problem).isEqualTo(EntryProblem.NoAmount)
    }

    @Test
    fun `62,40 mit Lena, Jonas und mir ergibt zweimal 20,80 in einer Gruppe`() {
        val draft = draft("62,40", lena, jonas)

        assertThat(draft.parts).containsExactly(Money(20_80), Money(20_80), Money(20_80))
        val entries = draft.entries()
        assertThat(entries.map { it.personId }).containsExactly(lena, jonas).inOrder()
        assertThat(entries.map { it.amount }).containsExactly(Money(20_80), Money(20_80))
        assertThat(entries.map { it.split }.distinct()).containsExactly(SplitInfo("gruppe", Money(62_40), 3))
    }

    @Test
    fun `16,50 pro Person bucht jedem 16,50, ohne Gruppe und ohne mich`() {
        val draft = draft("16,50", lena, jonas).copy(amountEach = true)

        assertThat(draft.problem).isNull()
        assertThat(draft.partOf(Party.Me)).isNull()
        val entries = draft.entries()
        assertThat(entries.map { it.personId }).containsExactly(lena, jonas).inOrder()
        assertThat(entries.map { it.amount }).containsExactly(Money(16_50), Money(16_50))
        assertThat(entries.map { it.split }.distinct()).containsExactly(null)
    }

    @Test
    fun `pro Person übergeht eine begonnene Aufteilung und vergisst sie nicht`() {
        val open = draft("40", lena, jonas).copy(splitKind = SplitKind.EXACT).withExact(Party.Me, "5")

        assertThat(open.problem).isEqualTo(EntryProblem.Unbalanced(Money(35_00)))
        assertThat(open.copy(amountEach = true).problem).isNull()
        assertThat(open.copy(amountEach = true).copy(amountEach = false).problem).isEqualTo(open.problem)
    }

    @Test
    fun `pro Person mit nur noch einer Person ist der volle Betrag`() {
        val draft = draft("16,50", lena, jonas).copy(amountEach = true).removePerson(jonas)

        assertThat(draft.isEach).isFalse()
        assertThat(draft.entries().single().amount).isEqualTo(Money(16_50))
    }

    @Test
    fun `pro Person wiederholt bekommt jeder einen Auftrag über den vollen Betrag`() {
        val orders = draft("16,50", lena, jonas).copy(amountEach = true, repeat = RecurrenceInput(today))
            .toStandingOrders { it.name }

        assertThat(orders.map { it.amount }).containsExactly(Money(16_50), Money(16_50))
    }

    @Test
    fun `mehrere Personen ohne mich teilen alles unter sich`() {
        val entries = draft("10", lena, jonas).copy(payerShare = false).entries()

        assertThat(entries.map { it.amount }).containsExactly(Money(5_00), Money(5_00))
        assertThat(entries.first().split).isEqualTo(SplitInfo("gruppe", Money(10_00), 2))
    }

    @Test
    fun `eine Person geteilt mit mir, den Restcent trage ich`() {
        val draft = draft("10,01", lena).copy(payerShare = true)

        assertThat(draft.partOf(Party.Me)).isEqualTo(Money(5_01))
        val entry = draft.entries().single()
        assertThat(entry.amount).isEqualTo(Money(5_00))
        assertThat(entry.split).isEqualTo(SplitInfo("gruppe", Money(10_01), 2))
    }

    @Test
    fun `Lena hat bezahlt bucht meinen Anteil mit Minus`() {
        val mine = draft("30", lena).withPayer(other = true)
        assertThat(mine.entries().single().amount).isEqualTo(Money(-30_00))
        assertThat(mine.entries().single().split).isNull()

        val shared = mine.copy(payerShare = true)
        assertThat(shared.entries().single().amount).isEqualTo(Money(-15_00))
        assertThat(shared.entries().single().split).isEqualTo(SplitInfo("gruppe", Money(30_00), 2))
    }

    @Test
    fun `hat die andere Person bezahlt, bleibt es bei einer`() {
        assertThat(draft("30", lena).withPayer(other = true).addPersons(listOf(jonas)).persons).containsExactly(lena)
        assertThat(draft("30", lena, jonas).withPayer(other = true).paidByOther).isFalse()
    }

    @Test
    fun `ab der zweiten Person bin ich wieder einbezogen`() {
        val alone = draft("30", lena).copy(payerShare = false)

        assertThat(alone.payerIncluded).isFalse()
        assertThat(alone.addPersons(listOf(jonas)).payerIncluded).isTrue()
        assertThat(alone.addPersons(listOf(jonas)).removePerson(jonas).payerIncluded).isFalse()
    }

    @Test
    fun `Anteile gewichten, null Anteile heißt keine Buchung`() {
        val draft = draft("40", lena, jonas).copy(splitKind = SplitKind.SHARES)
            .withShares(Party.Me, 1)
            .withShares(Party.Other(lena), 3)
            .withShares(Party.Other(jonas), 0)

        val entry = draft.entries().single()
        assertThat(entry.personId).isEqualTo(lena)
        assertThat(entry.amount).isEqualTo(Money(30_00))
    }

    @Test
    fun `Anteile nur bei mir oder nirgends sperren das Speichern`() {
        val draft = draft("40", lena).copy(payerShare = true, splitKind = SplitKind.SHARES)
            .withShares(Party.Other(lena), 0)

        assertThat(draft.problem).isEqualTo(EntryProblem.NobodyOwes)
        assertThat(draft.withShares(Party.Me, 0).problem).isEqualTo(EntryProblem.NoShares)
    }

    @Test
    fun `feste Beträge sperren, bis die Summe passt`() {
        val open = draft("62,40", lena, jonas).copy(splitKind = SplitKind.EXACT)
            .withExact(Party.Me, "20")
            .withExact(Party.Other(lena), "30")
            .withExact(Party.Other(jonas), "9,20")
        assertThat(open.problem).isEqualTo(EntryProblem.Unbalanced(Money(3_20)))
        assertThat(open.parts).isEmpty()

        val over = open.withExact(Party.Other(jonas), "15,60")
        assertThat(over.problem).isEqualTo(EntryProblem.Unbalanced(Money(-3_20)))

        val fits = open.withExact(Party.Other(jonas), "12.40")
        assertThat(fits.problem).isNull()
        assertThat(fits.entries().map { it.amount }).containsExactly(Money(30_00), Money(12_40)).inOrder()
    }

    @Test
    fun `ohne Titel gilt die Kategorie, sonst der Titel ohne Leerraum`() {
        val draft = draft("5", lena).toggleCategory(Category.FOOD)

        assertThat(draft.entries().single().title).isEqualTo("FOOD")
        assertThat(draft.copy(title = " Pizza ").entries().single().title).isEqualTo("Pizza")
        assertThat(draft.toggleCategory(Category.FOOD).category).isNull()
    }

    @Test
    fun `Ändern behält ID, Person, Richtung, Gruppe und Dauerauftrag`() {
        val entry = Entry(
            id = EntryId(7),
            personId = lena,
            kind = EntryKind.EXPENSE,
            amount = Money(-20_80),
            title = "FOOD",
            category = Category.FOOD,
            date = today.minusDays(3),
            split = SplitInfo("huette", Money(62_40), 3),
            standingOrderId = StandingOrderId(4),
            occurrenceDate = today.minusDays(3),
            createdAt = Instant.EPOCH,
        )
        val draft = EntryDraft.of(entry) { it.name }
        assertThat(draft.title).isEmpty()
        assertThat(draft.problem).isNull()
        assertThat(draft.applyTo(entry) { it.name }).isEqualTo(entry)

        val changed = draft.copy(amount = AmountInput("25"), date = today).toggleCategory(Category.TRAVEL)
            .applyTo(entry) { it.name }
        assertThat(changed)
            .isEqualTo(entry.copy(amount = Money(-25_00), title = "TRAVEL", category = Category.TRAVEL, date = today))
    }

    @Test
    fun `Sichern und Wiederherstellen verliert nichts`() {
        val draft = draft("62,", lena, jonas)
            .copy(title = "Hütte", category = Category.HOME, splitKind = SplitKind.EXACT, payerShare = true)
            .copy(amountEach = true)
            .withShares(Party.Other(jonas), 2)
            .withExact(Party.Me, "20,")

        val json = Json.encodeToString(SavedEntryDraft.of(draft))

        assertThat(Json.decodeFromString<SavedEntryDraft>(json).toDraft()).isEqualTo(draft)
    }
}
