package io.github.benjaminbiber.quitt.core.payment

/** Geprüfte IBAN. [value] ist die Schreibweise ohne Leerzeichen in Großbuchstaben. */
@JvmInline
public value class Iban private constructor(public val value: String) {
    /** Vierergruppen zum Lesen: `DE89 3704 0044 0532 0130 00`. */
    public val formatted: String get() = value.chunked(4).joinToString(" ")

    override fun toString(): String = formatted

    public companion object {
        private val pattern = Regex("[A-Z]{2}[0-9]{2}[A-Z0-9]+")
        private val whitespace = Regex("[\\s\\u00A0\\u202F]+")
        private val lengthByCountry = mapOf("DE" to 22, "AT" to 20, "CH" to 21)
        private val otherLengths = 15..34

        /** Liest eine Eingabe, auch mit Leerzeichen und Kleinbuchstaben. Länge oder Prüfziffer falsch: `null`. */
        public fun parse(text: String): Iban? {
            val compact = text.replace(whitespace, "").uppercase()
            if (!pattern.matches(compact)) return null
            val expected = lengthByCountry[compact.take(2)]
            val lengthFits = if (expected != null) compact.length == expected else compact.length in otherLengths
            return if (lengthFits && remainder(compact) == 1) Iban(compact) else null
        }

        /** Modulo 97 nach ISO 13616: die ersten vier Zeichen ans Ende, Buchstaben als 10 bis 35. */
        private fun remainder(iban: String): Int = (iban.drop(4) + iban.take(4)).fold(0) { rest, char ->
            val digit = char.digitToInt(radix = 36)
            (rest * (if (digit > 9) 100 else 10) + digit) % 97
        }
    }
}
