package io.github.benjaminbiber.quitt.core.money

/** Liest nicht negative Beträge wie `12,50`, `12.50` oder `1.234,56 €`. Mehrdeutiges ergibt `null`. */
public object MoneyParser {
    private val grouped = Regex("""(\d{1,3}(?:\.\d{3})+)(?:,(\d{1,2}))?""")
    private val plain = Regex("""(\d+)(?:[.,](\d{1,2}))?""")

    public fun parse(text: String): Money? {
        val cleaned = text.replace("€", "").trim()
        val match = grouped.matchEntire(cleaned) ?: plain.matchEntire(cleaned) ?: return null
        val whole = match.groupValues[1].replace(".", "").toLongOrNull() ?: return null
        val fraction = match.groupValues[2].padEnd(2, '0').toLong()
        if (whole > Long.MAX_VALUE / 100 - 1) return null
        return Money(whole * 100 + fraction)
    }
}
