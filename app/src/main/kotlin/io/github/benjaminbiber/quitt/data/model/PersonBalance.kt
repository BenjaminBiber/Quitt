package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.money.Money
import java.time.LocalDate

/** Person mit Saldo; positiv = die Person schuldet mir. */
data class PersonBalance(
    val person: Person,
    val balance: Money,
    val entryCount: Int,
    val lastEntryTitle: String?,
    val lastEntryDate: LocalDate?,
)
