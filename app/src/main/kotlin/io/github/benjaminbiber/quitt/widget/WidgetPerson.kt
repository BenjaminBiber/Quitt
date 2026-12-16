package io.github.benjaminbiber.quitt.widget

import io.github.benjaminbiber.quitt.core.money.Money

/** Ein offener Posten im Widget: Name und Saldo aus meiner Sicht. */
data class WidgetPerson(val name: String, val balance: Money)
