package io.github.benjaminbiber.quitt.core.search

import java.text.Normalizer

private val COMBINING_MARKS = Regex("\\p{M}+")
private val NON_DIGITS = Regex("[^0-9]")

/** „Zoë Müller“ → „zoe muller“: klein, ohne Akzente, ß als ss. */
public fun searchKey(text: String): String = Normalizer
    .normalize(text, Normalizer.Form.NFD)
    .replace(COMBINING_MARKS, "")
    .replace("ß", "ss")
    .lowercase()
    .trim()

/**
 * Passt [query] zu Name oder Nummer? Namen ohne Rücksicht auf Groß-/Kleinschreibung und Akzente,
 * Nummern nur über die Ziffern, damit „0151 23“ auch „+49 151 23…“ nicht verfehlt, wenn die Ziffern folgen.
 * Eine leere Suche passt immer.
 */
public fun matchesSearch(query: String, name: String, phone: String?): Boolean {
    val key = searchKey(query)
    if (key.isEmpty()) return true
    if (searchKey(name).contains(key)) return true
    val digits = query.replace(NON_DIGITS, "")
    if (digits.isEmpty() || phone == null) return false
    val phoneDigits = phone.replace(NON_DIGITS, "")
    return phoneDigits.contains(digits) || phoneDigits.contains(digits.trimStart('0'))
}
