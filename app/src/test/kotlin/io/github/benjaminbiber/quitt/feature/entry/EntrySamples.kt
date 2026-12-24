package io.github.benjaminbiber.quitt.feature.entry

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.SplitInfo
import io.github.benjaminbiber.quitt.ui.components.GalleryPeople
import java.time.Instant

/** Erfundene Zustände des Editors; [mockup] entspricht der Bildvorlage „Anschreiben“. */
internal object EntrySamples {
    val lena = PersonId(1)
    val jonas = PersonId(2)

    val empty = state(EntryDraft(date = Fixtures.today))

    val mockup = state(
        EntryDraft(
            date = Fixtures.today,
            persons = listOf(lena, jonas),
            amount = AmountInput("62,40"),
            category = Category.FOOD,
        ),
    )

    val each = state(mockup.draft.copy(amount = AmountInput("16,5"), amountEach = true))

    val single = state(mockup.draft.removePerson(jonas))

    val unbalanced = state(
        mockup.draft.copy(splitKind = SplitKind.EXACT)
            .withExact(Party.Me, "20")
            .withExact(Party.Other(lena), "30")
            .withExact(Party.Other(jonas), "9,20"),
    )

    val distributing = mockup.copy(distributing = true)

    val editing = Entry(
        id = EntryId(7),
        personId = lena,
        kind = EntryKind.EXPENSE,
        amount = Money(62_40),
        title = "Hüttenwochenende",
        category = Category.HOME,
        date = Fixtures.today.minusDays(4),
        split = SplitInfo("huette", Money(249_60), 4),
        standingOrderId = null,
        occurrenceDate = null,
        createdAt = Instant.EPOCH,
    ).let { state(EntryDraft.of(it) { category -> category.name }).copy(entry = it, editing = true) }

    fun state(draft: EntryDraft) =
        EntryEditorState(draft = draft, today = Fixtures.today, people = GalleryPeople.balances(Fixtures.today))
}
