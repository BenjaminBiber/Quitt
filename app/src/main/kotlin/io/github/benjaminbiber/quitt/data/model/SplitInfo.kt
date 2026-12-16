package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.money.Money

/** Gemeinsame Ausgabe, aus der eine Buchung stammt. */
data class SplitInfo(val groupId: String, val total: Money, val partyCount: Int)
