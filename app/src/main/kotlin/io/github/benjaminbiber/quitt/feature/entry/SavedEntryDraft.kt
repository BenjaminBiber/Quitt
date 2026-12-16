package io.github.benjaminbiber.quitt.feature.entry

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceEndKind
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceInput
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** [EntryDraft] in einer Form, die als JSON im `SavedStateHandle` den Prozesstod übersteht. */
@Serializable
internal data class SavedEntryDraft(
    val epochDay: Long,
    val persons: List<Long>,
    val paidByOther: Boolean,
    val amount: String,
    val payerShare: Boolean?,
    val splitKind: SplitKind,
    val shares: List<SavedPart<Int>>,
    val exact: List<SavedPart<String>>,
    val title: String,
    val category: Category?,
    val repeat: SavedRepeat? = null,
    val amountEach: Boolean = false,
) {
    /** Wiederholung ohne Start: Der Start ist immer das Datum der Buchung. */
    @Serializable
    data class SavedRepeat(
        val frequency: Frequency,
        val interval: Int,
        val end: RecurrenceEndKind,
        val endEpochDay: Long,
        val endCount: Int,
    ) {
        fun toInput(start: LocalDate): RecurrenceInput =
            RecurrenceInput(start, frequency, interval, end, LocalDate.ofEpochDay(endEpochDay), endCount)

        companion object {
            fun of(input: RecurrenceInput): SavedRepeat =
                SavedRepeat(input.frequency, input.interval, input.end, input.endDate.toEpochDay(), input.endCount)
        }
    }

    /** [personId] `null` = ich. */
    @Serializable
    data class SavedPart<T>(val personId: Long?, val value: T) {
        fun party(): Party = personId?.let { Party.Other(PersonId(it)) } ?: Party.Me
    }

    fun toDraft(): EntryDraft = EntryDraft(
        date = LocalDate.ofEpochDay(epochDay),
        persons = persons.map(::PersonId),
        paidByOther = paidByOther,
        amount = AmountInput(amount),
        payerShare = payerShare,
        splitKind = splitKind,
        shares = shares.associate { it.party() to it.value },
        exact = exact.associate { it.party() to AmountInput(it.value) },
        title = title,
        category = category,
        repeat = repeat?.toInput(LocalDate.ofEpochDay(epochDay)),
        amountEach = amountEach,
    )

    companion object {
        fun of(draft: EntryDraft): SavedEntryDraft = SavedEntryDraft(
            epochDay = draft.date.toEpochDay(),
            persons = draft.persons.map { it.value },
            paidByOther = draft.paidByOther,
            amount = draft.amount.digits,
            payerShare = draft.payerShare,
            splitKind = draft.splitKind,
            shares = draft.shares.map { (party, count) -> SavedPart(party.personId(), count) },
            exact = draft.exact.map { (party, input) -> SavedPart(party.personId(), input.digits) },
            title = draft.title,
            category = draft.category,
            repeat = draft.repeat?.let(SavedRepeat::of),
            amountEach = draft.amountEach,
        )

        private fun Party.personId(): Long? = (this as? Party.Other)?.id?.value
    }
}
