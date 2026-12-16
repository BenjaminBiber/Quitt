package io.github.benjaminbiber.quitt.feature.settle

import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import java.time.LocalDate

/** Was die Seite „Quitt machen“ zeigt. */
sealed interface SettleState {
    data object Loading : SettleState

    /** Hier gibt es nichts (mehr) zu tun: zurück zur Person. [last] bleibt während des Übergangs stehen. */
    data class Closed(val last: Input? = null) : SettleState

    /** Alles ist ausgeglichen: „Quitt!“. [last] ist die Eingabe, aus der die gelbe Fläche wächst. */
    data class Settled(val last: Input) : SettleState

    data class Input(
        val name: String,
        /** Positiv = die Person gibt mir, negativ = ich gebe ihr. Nie null. */
        val balance: Money,
        val today: LocalDate,
        val partial: Boolean = false,
        val amount: AmountInput = AmountInput(),
        val method: SettleMethod? = null,
        val date: LocalDate = today,
        /** Der Saldo hat sich geändert, während die Seite offen war. */
        val balanceChanged: Boolean = false,
    ) : SettleState {
        val open: Money get() = balance.abs()
        val paid: Money get() = if (partial) amount.money else open
        val tooMuch: Boolean get() = paid > open
        val canBook: Boolean get() = paid.isPositive && !tooMuch
        val settles: Boolean get() = paid == open
        val remaining: Money get() = open - paid

        /**
         * Übernimmt einen neuen Saldo. Passt der Teilbetrag nicht mehr dazu (zu hoch oder andere Richtung),
         * gilt wieder der volle Saldo.
         */
        fun withBalance(new: Money): Input {
            if (new == balance) return this
            val keepPart = partial && new.isPositive == balance.isPositive && amount.money <= new.abs()
            return copy(
                balance = new,
                partial = keepPart,
                amount = if (keepPart) amount else AmountInput(),
                balanceChanged = true,
            )
        }
    }
}
