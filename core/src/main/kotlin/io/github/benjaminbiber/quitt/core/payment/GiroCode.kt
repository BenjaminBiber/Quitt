package io.github.benjaminbiber.quitt.core.payment

import io.github.benjaminbiber.quitt.core.money.Money

/** Inhalt eines GiroCodes (EPC069-12, Version 002), den Banking-Apps als Überweisung einlesen. */
public object GiroCode {
    private const val MAX_HOLDER = 70
    private const val MAX_PURPOSE = 140
    private const val MAX_BYTES = 331
    private val amounts = Money(1)..Money(99_999_999_999)
    private val separators = Regex("[\\s\\p{Cntrl}]+")

    /**
     * Zeilen des Codes, getrennt mit `\n`. Zu lange Angaben werden gekürzt, Umbrüche darin zu Leerzeichen.
     * Ohne Namen oder bei einem Betrag außerhalb von 0,01 bis 999.999.999,99 € gibt es keinen Code: `null`.
     */
    public fun content(holder: String, iban: Iban, amount: Money, purpose: String): String? {
        val name = holder.singleLine()
        if (name.isEmpty() || amount !in amounts) return null
        val withoutTexts = lines("", iban, amount, "").utf8Size()
        val shortName = name.limit(MAX_HOLDER, MAX_BYTES - withoutTexts)
        val shortPurpose = purpose.singleLine().limit(MAX_PURPOSE, MAX_BYTES - withoutTexts - shortName.utf8Size())
        // Nach dem letzten gefüllten Feld folgt kein Umbruch mehr.
        return lines(shortName, iban, amount, shortPurpose).trimEnd('\n')
    }

    private fun lines(name: String, iban: Iban, amount: Money, purpose: String): String = listOf(
        "BCD",
        "002",
        "1",
        "SCT",
        "", // BIC
        name,
        iban.value,
        "EUR${amount.toDecimalString()}",
        "", // Zweckcode
        "", // strukturierte Referenz
        purpose,
    ).joinToString("\n")

    private fun String.singleLine(): String = replace(separators, " ").trim()

    private fun String.utf8Size(): Int = toByteArray(Charsets.UTF_8).size

    /** Kürzt auf höchstens [maxChars] Zeichen und [maxBytes] Byte, ohne ein Zeichen zu zerschneiden. */
    private fun String.limit(maxChars: Int, maxBytes: Int): String {
        var end = 0
        var bytes = 0
        while (end < length) {
            val next = offsetByCodePoints(end, 1)
            bytes += substring(end, next).utf8Size()
            if (next > maxChars || bytes > maxBytes) break
            end = next
        }
        return take(end).trim()
    }
}
