package io.github.benjaminbiber.quitt.core.money

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Geldbetrag in Euro, gespeichert in ganzen Cent. Gerechnet wird nie mit `Double`.
 *
 * Vorzeichen bei Salden: positiv = die andere Person schuldet mir etwas, negativ = ich schulde ihr etwas.
 */
@JvmInline
public value class Money(public val cents: Long) : Comparable<Money> {
    public val isZero: Boolean get() = cents == 0L
    public val isPositive: Boolean get() = cents > 0L
    public val isNegative: Boolean get() = cents < 0L

    public operator fun plus(other: Money): Money = Money(Math.addExact(cents, other.cents))

    public operator fun minus(other: Money): Money = Money(Math.subtractExact(cents, other.cents))

    public operator fun unaryMinus(): Money = Money(Math.negateExact(cents))

    public fun abs(): Money = if (isNegative) -this else this

    override fun compareTo(other: Money): Int = cents.compareTo(other.cents)

    /** Formatiert als Euro-Betrag, in deutscher Schreibweise etwa `1.234,56 €`. */
    public fun format(locale: Locale = Locale.GERMANY): String = NumberFormat
        .getCurrencyInstance(locale)
        .apply { currency = EURO }
        .format(cents.toBigDecimal().movePointLeft(2))

    public companion object {
        private val EURO: Currency = Currency.getInstance("EUR")

        public val ZERO: Money = Money(0L)

        /** Betrag aus Euro und Cent, etwa `Money.of(12, 50)` für 12,50 €. */
        public fun of(euros: Long, cents: Int = 0): Money {
            require(cents in 0..99) { "Cent müssen zwischen 0 und 99 liegen: $cents" }
            val whole = Math.multiplyExact(euros, 100L)
            return Money(if (euros < 0) whole - cents else whole + cents)
        }
    }
}

/** Summe aller Beträge; leere Liste ergibt 0,00 €. */
public fun Iterable<Money>.sum(): Money = fold(Money.ZERO, Money::plus)
