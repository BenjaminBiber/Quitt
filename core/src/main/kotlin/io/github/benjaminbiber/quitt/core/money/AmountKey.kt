package io.github.benjaminbiber.quitt.core.money

/** Taste der Zifferntastatur für Beträge. */
public sealed interface AmountKey {
    public data class Digit(val value: Int) : AmountKey {
        init {
            require(value in 0..9) { "Ziffer muss zwischen 0 und 9 liegen: $value" }
        }
    }

    public data object Comma : AmountKey

    public data object Delete : AmountKey

    public data object Clear : AmountKey
}
