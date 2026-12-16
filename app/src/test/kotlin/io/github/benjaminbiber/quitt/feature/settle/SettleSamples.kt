package io.github.benjaminbiber.quitt.feature.settle

import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures

/** Erfundene Eingaben: Lena Maurer mit 96,40 € wie in der Bildvorlage. */
object SettleSamples {
    fun input(name: String = "Lena Maurer", cents: Long = 96_40, partial: String? = null) = SettleState.Input(
        name = name,
        balance = Money(cents),
        today = Fixtures.today,
        partial = partial != null,
        amount = AmountInput(partial.orEmpty()),
    )
}
