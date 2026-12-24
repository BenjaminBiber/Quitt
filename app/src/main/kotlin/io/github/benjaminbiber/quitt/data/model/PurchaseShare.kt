package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.money.Money

/** Was eine Person von einer aufgeteilten Anschaffung trägt, aus der Buchung bei ihr. */
data class PurchaseShare(val personName: String, val amount: Money)
