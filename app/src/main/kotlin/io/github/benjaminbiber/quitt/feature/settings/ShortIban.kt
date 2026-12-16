package io.github.benjaminbiber.quitt.feature.settings

private const val EDGE = 4

/** „DE89 … 3000“: genug zum Wiedererkennen, zu wenig zum Abschreiben. */
internal fun shortIban(iban: String): String {
    val compact = iban.filterNot(Char::isWhitespace)
    return if (compact.length <= 2 * EDGE) compact else "${compact.take(EDGE)} … ${compact.takeLast(EDGE)}"
}
