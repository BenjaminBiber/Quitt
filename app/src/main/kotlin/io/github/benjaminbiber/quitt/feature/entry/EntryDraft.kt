package io.github.benjaminbiber.quitt.feature.entry

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.money.sum
import io.github.benjaminbiber.quitt.core.split.Split
import io.github.benjaminbiber.quitt.core.split.SplitCalculator
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.NewEntry
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.SplitInfo
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceInput
import java.time.LocalDate

/**
 * Was gerade angeschrieben wird, mit allen Regeln zum Teilen (FR-10 bis FR-12), ohne Android.
 *
 * Bezahlt habe ich oder, bei [paidByOther], die eine gewählte Person. [payerShare] sagt, ob der Zahlende
 * selbst einen Teil trägt; `null` ist der Standard: bei einer Person nein, bei mehreren ja.
 * Mit [amountEach] gilt der Betrag für jede der gewählten Personen, geteilt wird dann nichts.
 */
data class EntryDraft(
    val date: LocalDate,
    val persons: List<PersonId> = emptyList(),
    val paidByOther: Boolean = false,
    val amount: AmountInput = AmountInput(),
    val amountEach: Boolean = false,
    val payerShare: Boolean? = null,
    val splitKind: SplitKind = SplitKind.EQUAL,
    val shares: Map<Party, Int> = emptyMap(),
    val exact: Map<Party, AmountInput> = emptyMap(),
    val title: String = "",
    val category: Category? = null,
    val repeat: RecurrenceInput? = null,
) {
    /** [amountEach] zählt erst ab zwei Personen; bei einer ist es dasselbe wie der Gesamtbetrag. */
    val isEach: Boolean get() = amountEach && persons.size > 1

    val payerIncluded: Boolean get() = payerShare ?: (persons.size > 1)

    /** Ich zuerst, dann die Auswahl: In dieser Reihenfolge werden Restcents verteilt. */
    val parties: List<Party>
        get() {
            val others = persons.map(Party::Other)
            return when {
                others.isEmpty() -> emptyList()
                isEach -> others
                payerIncluded -> listOf(Party.Me) + others
                paidByOther -> listOf(Party.Me)
                else -> others
            }
        }

    val isShared: Boolean get() = !isEach && parties.size > 1

    /** Teile in der Reihenfolge von [parties]; leer, solange sich der Betrag nicht aufteilen lässt. */
    val parts: List<Money>
        get() = if (parties.isEmpty() || !amount.money.isPositive || splitProblem != null) {
            emptyList()
        } else if (isEach) {
            parties.map { amount.money }
        } else {
            SplitCalculator.split(amount.money, parties.size, split)
        }

    /** Warum die Aufteilung nicht aufgeht, unabhängig davon, ob sonst noch etwas fehlt. */
    val splitProblem: EntryProblem?
        get() = when (val split = split) {
            Split.Equal -> null
            is Split.Shares -> EntryProblem.NoShares.takeIf { split.shares.all { it == 0 } }
            is Split.Exact ->
                (amount.money - split.amounts.sum()).takeUnless { it.isZero }?.let(EntryProblem::Unbalanced)
        }

    /** Was dem Speichern im Weg steht; `null` = alles da. */
    val problem: EntryProblem?
        get() = when {
            persons.isEmpty() -> EntryProblem.NoPerson
            !amount.money.isPositive -> EntryProblem.NoAmount
            splitProblem != null -> splitProblem
            debts().isEmpty() -> EntryProblem.NobodyOwes
            repeat != null && repeatInput?.recurrence == null -> EntryProblem.RepeatEndsBeforeStart
            else -> null
        }

    /** [repeat] mit dem Datum der Buchung als Start; `null` ohne Wiederholung. */
    val repeatInput: RecurrenceInput? get() = repeat?.copy(start = date)

    private val split: Split
        get() = when {
            !isShared || splitKind == SplitKind.EQUAL -> Split.Equal
            splitKind == SplitKind.SHARES -> Split.Shares(parties.map(::sharesOf))
            else -> Split.Exact(parties.map { exactOf(it).money })
        }

    fun sharesOf(party: Party): Int = shares[party] ?: 1

    fun exactOf(party: Party): AmountInput = exact[party] ?: AmountInput()

    /** Teil von [party] oder `null`, solange sich der Betrag nicht aufteilen lässt. */
    fun partOf(party: Party): Money? = parts.getOrNull(parties.indexOf(party))

    fun press(key: AmountKey): EntryDraft = copy(amount = amount.press(key))

    /** Hat die andere Person bezahlt, bleibt es bei einer (FR-12). */
    fun addPersons(ids: List<PersonId>): EntryDraft {
        val all = (persons + ids).distinct()
        val allowed = if (paidByOther) all.take(1) else all
        // Ab der zweiten Person ist Teilen mit mir wieder der Standard.
        val grown = persons.size <= 1 && allowed.size > 1
        return copy(persons = allowed, payerShare = if (grown) null else payerShare)
    }

    fun removePerson(id: PersonId): EntryDraft = copy(
        persons = persons - id,
        shares = shares - Party.Other(id),
        exact = exact - Party.Other(id),
    )

    /** „Lena hat bezahlt“ geht nur, solange höchstens eine Person gewählt ist. */
    fun withPayer(other: Boolean): EntryDraft = if (other && persons.size > 1) this else copy(paidByOther = other)

    fun withShares(party: Party, count: Int): EntryDraft =
        copy(shares = shares + (party to count.coerceIn(0, MAX_SHARES)))

    fun withExact(party: Party, text: String): EntryDraft = copy(exact = exact + (party to AmountInput.typed(text)))

    /** Nochmal dieselbe Kategorie hebt die Auswahl auf. */
    fun toggleCategory(value: Category): EntryDraft = copy(category = value.takeIf { it != category })

    /**
     * Eine Buchung je Person mit offenem Teil; beim Aufteilen verweisen sie auf die Anschaffung [purchaseId].
     * Nur aufrufen, wenn [problem] `null` ist.
     */
    fun toEntries(
        groupId: String,
        purchaseId: PurchaseId? = null,
        categoryName: (Category) -> String,
    ): List<NewEntry> {
        check(problem == null) { "Noch nicht vollständig: $problem" }
        val info = if (isShared) SplitInfo(groupId, amount.money, parties.size) else null
        return debts().map { (person, debt) ->
            NewEntry(
                personId = person,
                kind = EntryKind.EXPENSE,
                amount = debt,
                title = titleOr(categoryName),
                category = category ?: Category.OTHER,
                date = date,
                split = info,
                standingOrderId = null,
                occurrenceDate = null,
                purchaseId = purchaseId,
            )
        }
    }

    /**
     * Mit [repeat]: je Person ein automatischer Dauerauftrag mit ihrem Anteil, Start am Datum der Buchung
     * (FR-34). Die erste Buchung legt der `StandingOrderProcessor` an, nicht der Editor.
     * Nur aufrufen, wenn [problem] `null` ist und es [repeat] gibt.
     */
    fun toStandingOrders(categoryName: (Category) -> String): List<NewStandingOrder> {
        check(problem == null) { "Noch nicht vollständig: $problem" }
        val recurrence = checkNotNull(repeatInput?.recurrence) { "Keine Wiederholung" }
        return debts().map { (person, debt) ->
            NewStandingOrder(
                personId = person,
                amount = debt,
                title = titleOr(categoryName),
                category = category ?: Category.OTHER,
                recurrence = recurrence,
                mode = BookingMode.AUTOMATIC,
            )
        }
    }

    /** Ändert nur Betrag, Titel, Kategorie und Datum. ID, Person, Richtung und Gruppe bleiben. */
    fun applyTo(entry: Entry, categoryName: (Category) -> String): Entry = entry.copy(
        amount = if (entry.amount.isNegative) -amount.money else amount.money,
        title = titleOr(categoryName),
        category = category ?: Category.OTHER,
        date = date,
    )

    private fun titleOr(categoryName: (Category) -> String): String =
        title.trim().ifEmpty { categoryName(category ?: Category.OTHER) }

    /** Buchungsbeträge aus meiner Sicht, ohne Teile von 0,00 €. */
    private fun debts(): List<Pair<PersonId, Money>> {
        val debts = if (paidByOther) {
            listOfNotNull(partOf(Party.Me)?.let { persons.single() to -it })
        } else {
            persons.mapNotNull { id -> partOf(Party.Other(id))?.let { id to it } }
        }
        return debts.filterNot { (_, debt) -> debt.isZero }
    }

    companion object {
        const val MAX_SHARES = 99

        /** Entwurf zum Ändern von [entry]; ein Titel, der nur die Kategorie nennt, zählt als keiner. */
        fun of(entry: Entry, categoryName: (Category) -> String): EntryDraft = EntryDraft(
            date = entry.date,
            persons = listOf(entry.personId),
            paidByOther = entry.amount.isNegative,
            amount = AmountInput.of(entry.amount),
            payerShare = false,
            title = entry.title.takeUnless { it == categoryName(entry.category) }.orEmpty(),
            category = entry.category,
        )

        /** Entwurf zum Aufteilen von [purchase]: alles übernommen, es fehlen nur die Personen. */
        fun of(purchase: Purchase, categoryName: (Category) -> String): EntryDraft = EntryDraft(
            date = purchase.date,
            amount = AmountInput.of(purchase.amount),
            title = purchase.title.takeUnless { it == categoryName(purchase.category) }.orEmpty(),
            category = purchase.category,
        )
    }
}
