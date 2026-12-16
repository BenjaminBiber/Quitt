package io.github.benjaminbiber.quitt.core.insights

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money

/** Ausgelegter Betrag einer Kategorie, [percent] ist der kaufmännisch gerundete Anteil am Gesamtbetrag. */
public data class CategoryTotal(val category: Category, val spent: Money, val percent: Int)
