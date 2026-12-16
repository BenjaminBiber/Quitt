package io.github.benjaminbiber.quitt.feature.standing

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import java.time.Instant
import java.time.LocalDate
import org.junit.Test

class StandingOrderDraftTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val lena = PersonId(1)
    private val fresh = StandingOrderDraft(recurrence = RecurrenceInput(start = today))

    @Test
    fun `ohne Person und Betrag lässt sich nichts speichern`() {
        assertThat(fresh.problem).isEqualTo(StandingOrderProblem.NO_PERSON)
        assertThat(fresh.copy(personId = lena).problem).isEqualTo(StandingOrderProblem.NO_AMOUNT)
        assertThat(fresh.copy(personId = lena, amount = AmountInput("12")).problem).isNull()
    }

    @Test
    fun `Ende vor dem Start wird gemeldet`() {
        val draft = fresh.copy(
            personId = lena,
            amount = AmountInput("12"),
            recurrence = fresh.recurrence.copy(end = RecurrenceEndKind.ON, endDate = today.minusDays(3)),
        )

        assertThat(draft.problem).isEqualTo(StandingOrderProblem.NO_OCCURRENCE)
    }

    @Test
    fun `Ich schulde Lena ergibt einen negativen Betrag und ohne Titel die Kategorie`() {
        val draft = fresh.copy(personId = lena, owedToMe = false, amount = AmountInput("10"))

        val order = draft.toNew { it.name }

        assertThat(order.amount).isEqualTo(Money(-10_00))
        assertThat(order.title).isEqualTo("SUBSCRIPTION")
        assertThat(order.category).isEqualTo(Category.SUBSCRIPTION)
        assertThat(order.mode).isEqualTo(BookingMode.AUTOMATIC)
        assertThat(order.recurrence.start).isEqualTo(today)
    }

    @Test
    fun `Ändern behält Pause und Wassermarke`() {
        val order = StandingOrder(
            id = StandingOrderId(7),
            personId = lena,
            amount = Money(-10_00),
            title = "Garage",
            category = Category.HOME,
            recurrence = RecurrenceInput(start = LocalDate.of(2026, 1, 31)).recurrence!!,
            mode = BookingMode.AUTOMATIC,
            paused = true,
            processedUntil = LocalDate.of(2026, 11, 30),
            createdAt = Instant.EPOCH,
        )
        val draft = StandingOrderDraft.of(order) { it.name }
        assertThat(draft.owedToMe).isFalse()
        assertThat(draft.amount.display).isEqualTo("10")

        val changed = draft.copy(amount = AmountInput("12"), mode = BookingMode.ASK).applyTo(order) { it.name }

        assertThat(changed).isEqualTo(order.copy(amount = Money(-12_00), mode = BookingMode.ASK))
    }
}
