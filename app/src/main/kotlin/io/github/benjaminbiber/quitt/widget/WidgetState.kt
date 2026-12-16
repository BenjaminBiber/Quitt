package io.github.benjaminbiber.quitt.widget

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.money.sum
import io.github.benjaminbiber.quitt.data.model.PersonBalance

/** Was das Widget zeigt. */
sealed interface WidgetState {
    /** App-Sperre aktiv: Der Startbildschirm erfährt weder Namen noch Beträge. */
    data object Locked : WidgetState

    /** [total] mit Vorzeichen, [people] = die größten offenen Salden, größter zuerst. */
    data class Content(val total: Money, val people: List<WidgetPerson>) : WidgetState

    companion object {
        /** Glance zeigt höchstens zehn Teile je Spalte: fünf Personen und vier Abstände. */
        const val MAX_PEOPLE = 5

        fun of(balances: List<PersonBalance>, locked: Boolean): WidgetState {
            if (locked) return Locked
            return Content(
                total = balances.map { it.balance }.sum(),
                people = balances
                    .filterNot { it.balance.isZero }
                    .sortedWith(compareByDescending<PersonBalance> { it.balance.abs() }.thenBy { it.person.name })
                    .take(MAX_PEOPLE)
                    .map { WidgetPerson(it.person.name, it.balance) },
            )
        }
    }
}
