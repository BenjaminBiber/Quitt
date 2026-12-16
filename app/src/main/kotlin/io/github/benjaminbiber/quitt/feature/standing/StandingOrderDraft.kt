package io.github.benjaminbiber.quitt.feature.standing

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrder

/**
 * Was im Editor „Dauerauftrag“ gerade eingegeben ist, ohne Android. [owedToMe]: die Person schuldet mir,
 * sonst schulde ich ihr; der Betrag selbst ist immer ohne Vorzeichen.
 */
data class StandingOrderDraft(
    val recurrence: RecurrenceInput,
    val personId: PersonId? = null,
    val owedToMe: Boolean = true,
    val amount: AmountInput = AmountInput(),
    val title: String = "",
    val category: Category = Category.SUBSCRIPTION,
    val mode: BookingMode = BookingMode.AUTOMATIC,
) {
    /** Positiv = die Person schuldet mir. */
    val signedAmount: Money get() = if (owedToMe) amount.money else -amount.money

    val problem: StandingOrderProblem?
        get() = when {
            personId == null -> StandingOrderProblem.NO_PERSON
            !amount.money.isPositive -> StandingOrderProblem.NO_AMOUNT
            recurrence.recurrence == null -> StandingOrderProblem.NO_OCCURRENCE
            else -> null
        }

    /** Nur aufrufen, wenn [problem] `null` ist. */
    fun toNew(categoryName: (Category) -> String): NewStandingOrder {
        check(problem == null) { "Noch nicht vollständig: $problem" }
        return NewStandingOrder(
            personId = checkNotNull(personId),
            amount = signedAmount,
            title = titleOr(categoryName),
            category = category,
            recurrence = checkNotNull(recurrence.recurrence),
            mode = mode,
        )
    }

    /** Ändert Person, Betrag, Titel, Kategorie, Rhythmus und Modus; Pause und Wassermarke bleiben. */
    fun applyTo(order: StandingOrder, categoryName: (Category) -> String): StandingOrder {
        val new = toNew(categoryName)
        return order.copy(
            personId = new.personId,
            amount = new.amount,
            title = new.title,
            category = new.category,
            recurrence = new.recurrence,
            mode = new.mode,
        )
    }

    private fun titleOr(categoryName: (Category) -> String): String = title.trim().ifEmpty { categoryName(category) }

    companion object {
        /** Entwurf zum Ändern; ein Titel, der nur die Kategorie nennt, zählt als keiner. */
        fun of(order: StandingOrder, categoryName: (Category) -> String): StandingOrderDraft = StandingOrderDraft(
            recurrence = RecurrenceInput.of(order.recurrence),
            personId = order.personId,
            owedToMe = !order.amount.isNegative,
            amount = AmountInput.of(order.amount),
            title = order.title.takeUnless { it == categoryName(order.category) }.orEmpty(),
            category = order.category,
            mode = order.mode,
        )
    }
}
