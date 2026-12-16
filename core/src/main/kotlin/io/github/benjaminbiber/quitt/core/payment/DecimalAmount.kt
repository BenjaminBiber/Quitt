package io.github.benjaminbiber.quitt.core.payment

import io.github.benjaminbiber.quitt.core.money.Money

/** `96.40`: mit Punkt, immer zwei Stellen, ohne Tausendertrennung. */
internal fun Money.toDecimalString(): String = cents.toBigDecimal().movePointLeft(2).toPlainString()
