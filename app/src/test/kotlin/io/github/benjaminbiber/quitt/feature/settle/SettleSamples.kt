package io.github.benjaminbiber.quitt.feature.settle

import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.model.PersonId

/** Erfundene Eingaben: Lena Maurer mit 96,40 € wie in der Bildvorlage. */
object SettleSamples {
    fun input(name: String = "Lena Maurer", cents: Long = 96_40, partial: String? = null) = SettleState.Input(
        name = name,
        balance = Money(cents),
        today = Fixtures.today,
        partial = partial != null,
        amount = AmountInput(partial.orEmpty()),
    )

    /** Lena zahlt für Jonas mit: alles oder [partial]; für Mia könnte sie auch. */
    fun withOthers(selected: Boolean = true, partial: String = "") = input().copy(
        people = listOf(
            SettleOther(PersonId(2), "Jonas Seidl", null, Money(91_30), selected, AmountInput(partial)),
            SettleOther(PersonId(3), "Mia Brandt", null, Money(12_00)),
        ),
    )
}
