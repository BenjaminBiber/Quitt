package io.github.benjaminbiber.quitt.data.db

/** Buchung, die beim Aufteilen der Anschaffung [purchaseId] entstanden ist. */
data class PurchaseShareRow(val purchaseId: Long, val personName: String, val amountCents: Long)
