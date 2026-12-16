package io.github.benjaminbiber.quitt.core.insights

import io.github.benjaminbiber.quitt.core.money.Money
import java.time.YearMonth

/** Ausgelegter Betrag eines Monats, 0 € in Monaten ohne Buchung. */
public data class MonthTotal(val month: YearMonth, val spent: Money)
