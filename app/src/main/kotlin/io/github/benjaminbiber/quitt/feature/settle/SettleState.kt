package io.github.benjaminbiber.quitt.feature.settle

import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.money.sum
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.feature.person.firstName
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
        /** Für wen mitgezahlt werden kann, die Gewählten eingeschlossen. */
        val people: List<SettleOther> = emptyList(),
        /** Bei jemandem, für den mitgezahlt wird, hat sich der Saldo geändert. */
        val othersChanged: Boolean = false,
    ) : SettleState {
        val open: Money get() = balance.abs()
        val paid: Money get() = if (partial) amount.money else open
        val tooMuch: Boolean get() = paid > open
        val canBook: Boolean get() = paid.isPositive && !tooMuch && others.all { it.isValid }
        val settles: Boolean get() = paid == open
        val remaining: Money get() = open - paid

        /** Für wen mitgezahlt wird. */
        val others: List<SettleOther> get() = people.filter { it.selected }

        /** Was insgesamt den Besitzer wechselt. */
        val total: Money get() = paid + others.map { it.paid }.sum()

        /** Alle, die mit dieser Zahlung ganz quitt sind, mit Vornamen. */
        val settledNames: List<String>
            get() = listOfNotNull(shortName(name).takeIf { settles }) +
                others.filter { it.settles }.map { shortName(it.name) }

        /** Salden, die mit dieser Zahlung ganz verschwinden. */
        val settledBalance: Money
            get() = (if (settles) balance else Money.ZERO) + others.filter { it.settles }.map { it.balance }.sum()

        /** Vorname; heißt hier noch jemand so, der ganze Name. */
        fun shortName(full: String): String {
            val first = firstName(full)
            val same = people.count { firstName(it.name) == first } + if (firstName(name) == first) 1 else 0
            return if (same > 1) full else first
        }

        fun changeOther(id: PersonId, change: (SettleOther) -> SettleOther): Input =
            copy(people = people.map { if (it.id == id) change(it) else it })

        /**
         * Übernimmt alle [new] mit offenem Saldo in derselben Richtung. Wer schon gewählt war, bleibt es,
         * solange noch etwas offen ist.
         */
        fun withPeople(new: List<PersonBalance>): Input {
            val matching = new.filter { !it.balance.isZero && it.balance.isPositive == balance.isPositive }
            val old = people.associateBy { it.id }
            val fresh = matching.map { old[it.person.id]?.refreshed(it) ?: SettleOther.of(it) }
            val balances = fresh.associate { it.id to it.balance }
            return copy(people = fresh, othersChanged = othersChanged || others.any { balances[it.id] != it.balance })
        }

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
