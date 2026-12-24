package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.money.Money
import java.time.LocalDate

/** Position vor dem Speichern, ohne id und createdAt. */
data class NewPurchaseItem(val amount: Money, val title: String, val date: LocalDate)
