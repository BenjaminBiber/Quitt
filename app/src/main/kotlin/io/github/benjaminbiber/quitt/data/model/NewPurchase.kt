package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import java.time.LocalDate

/** Anschaffung vor dem Speichern, ohne id und createdAt. */
data class NewPurchase(val amount: Money, val title: String, val category: Category, val date: LocalDate)
