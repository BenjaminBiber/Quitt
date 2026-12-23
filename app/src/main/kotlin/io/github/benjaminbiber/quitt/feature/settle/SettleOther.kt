package io.github.benjaminbiber.quitt.feature.settle

import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId

/** Jemand mit offenem Saldo in derselben Richtung, für den mitgezahlt werden kann (FR-16). */
data class SettleOther(
    val id: PersonId,
    val name: String,
    val photoUri: String?,
    val balance: Money,
    val selected: Boolean = false,
    /** Leer = der ganze Saldo. */
    val amount: AmountInput = AmountInput(),
) {
    val open: Money get() = balance.abs()
    val paid: Money get() = if (amount.digits.isEmpty()) open else amount.money
    val tooMuch: Boolean get() = paid > open
    val isValid: Boolean get() = paid.isPositive && !tooMuch
    val settles: Boolean get() = paid == open
    val remaining: Money get() = open - paid

    /** Übernimmt Name, Foto und Saldo; ein Teilbetrag, der jetzt zu hoch wäre, wird zum ganzen Saldo. */
    fun refreshed(new: PersonBalance): SettleOther = copy(
        name = new.person.name,
        photoUri = new.person.photoUri,
        balance = new.balance,
        amount = if (new.balance != balance && amount.money > new.balance.abs()) AmountInput() else amount,
    )

    companion object {
        fun of(person: PersonBalance): SettleOther =
            SettleOther(person.person.id, person.person.name, person.person.photoUri, person.balance)
    }
}
