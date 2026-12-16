package io.github.benjaminbiber.quitt.core.insights

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.Money
import java.time.LocalDate

/** Was die Auswertung von einer Buchung wissen muss. Positiver [amount] = die Person schuldet mir. */
public data class InsightsEntry(val kind: EntryKind, val amount: Money, val category: Category, val date: LocalDate)
