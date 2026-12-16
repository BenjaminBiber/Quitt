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
        private val start = Regex("(?<![A-Za-z0-9])[A-Za-z]{2}[0-9]{2}")

        /** Längen der SEPA-Länder nach dem IBAN-Register. */
        private val lengthByCountry = mapOf(
            "AT" to 20, "BE" to 16, "BG" to 22, "CH" to 21, "CY" to 28, "CZ" to 24, "DE" to 22, "DK" to 18, "EE" to 20,
            "ES" to 24, "FI" to 18, "FR" to 27, "GB" to 22, "GR" to 27, "HR" to 21, "HU" to 28, "IE" to 22, "IS" to 26,
            "IT" to 27, "LI" to 21, "LT" to 20, "LU" to 20, "LV" to 21, "MC" to 27, "MT" to 31, "NL" to 18, "NO" to 15,
            "PL" to 28, "PT" to 25, "RO" to 24, "SE" to 24, "SI" to 19, "SK" to 24, "SM" to 27,
        )
        private val otherLengths = 15..34

        /** Liest eine Eingabe, auch mit Leerzeichen und Kleinbuchstaben. Länge oder Prüfziffer falsch: `null`. */
        public fun parse(text: String): Iban? {
            val compact = text.replace(whitespace, "").uppercase()
            if (!pattern.matches(compact)) return null
            val expected = lengthByCountry[compact.take(2)]
            val lengthFits = if (expected != null) compact.length == expected else compact.length in otherLengths
            return if (lengthFits && remainder(compact) == 1) Iban(compact) else null
        }

        /** Erste gültige IBAN in einem beliebigen Text, etwa `IBAN: DE89 … BIC: …` aus einer Banking-App. */
        public fun find(text: String): Iban? = text.lineSequence()
            .flatMap { line -> start.findAll(line).map { line.substring(it.range.first) } }
            .firstNotNullOfOrNull(::parseStart)

        /** Was hinter der IBAN steht, fällt nur bei bekannter Länge weg. Sonst muss die Zeile mit ihr enden. */
        private fun parseStart(text: String): Iban? {
            val compact = text.replace(whitespace, "")
            val length = lengthByCountry[compact.take(2).uppercase()] ?: compact.length
            return parse(compact.take(length))
        }

        /** Modulo 97 nach ISO 13616: die ersten vier Zeichen ans Ende, Buchstaben als 10 bis 35. */
        private fun remainder(iban: String): Int = (iban.drop(4) + iban.take(4)).fold(0) { rest, char ->
            val digit = char.digitToInt(radix = 36)
            (rest * (if (digit > 9) 100 else 10) + digit) % 97
        }
    }
}
