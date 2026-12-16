package io.github.benjaminbiber.quitt.core.money

/** Eingabe über die Zifferntastatur, unveränderlich. Höchstens 6 Stellen vor und 2 nach dem Komma. */
public data class AmountInput(val digits: String = "") {
    public fun press(key: AmountKey): AmountInput = when (key) {
        is AmountKey.Digit -> appendDigit(key.value)
        AmountKey.Comma -> if (COMMA in digits) this else AmountInput(digits.ifEmpty { "0" } + COMMA)
        AmountKey.Delete -> AmountInput(digits.dropLast(1))
        AmountKey.Clear -> AmountInput()
    }

    public val money: Money
        get() {
            val whole = digits.substringBefore(COMMA).toLongOrNull() ?: 0L
            val fraction = digits.substringAfter(COMMA, "").padEnd(2, '0').toLong()
            return Money(whole * 100 + fraction)
        }

    /** Anzeige beim Tippen, etwa `12,5`; leer ergibt `0`. */
    public val display: String get() = digits.ifEmpty { "0" }

    private fun appendDigit(digit: Int): AmountInput {
        if (COMMA in digits) {
            return if (digits.substringAfter(COMMA).length >= MAX_FRACTION) this else AmountInput(digits + digit)
        }
        if (digits == "0") return AmountInput(if (digit == 0) "0" else digit.toString())
        if (digits.length >= MAX_WHOLE) return this
        return AmountInput(digits + digit)
    }

    private companion object {
        const val COMMA = ','
        const val MAX_WHOLE = 6
        const val MAX_FRACTION = 2
    }
}
