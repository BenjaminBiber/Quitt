package io.github.benjaminbiber.quitt.core.reminder

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.payment.Iban

/**
 * Nachricht an eine Person, die mir [amount] schuldet.
 *
 * [titles] sind die Titel der Ausgaben, neueste zuerst; genannt werden höchstens drei verschiedene.
 * Zahlungsdaten, die fehlen, fehlen auch im Text.
 */
public data class ReminderText(
    val name: String,
    val amount: Money,
    val titles: List<String> = emptyList(),
    val payPalUrl: String? = null,
    val iban: Iban? = null,
    val holder: String = "",
) {
    /** Die genannten Posten: „Hüttenwochenende, Handyvertrag, Festivalticket“, ohne Posten leer. */
    val items: String
        get() = titles.map(String::trim).filter(String::isNotEmpty).distinct().take(MAX_ITEMS).joinToString(", ")

    public fun compose(tone: ReminderTone): String =
        listOf(message(tone), paymentLines()).filter(String::isNotEmpty).joinToString("\n\n")

    private fun message(tone: ReminderTone): String {
        val sum = amount.format()
        val details = if (items.isEmpty()) "" else " ($items)"
        return when (tone) {
            ReminderTone.CASUAL ->
                "Hey $name, kleine Erinnerung: Da sind noch $sum offen$details. " +
                    "Magst du mir das bei Gelegenheit schicken?"
            ReminderTone.SHORT -> "Hi $name, noch offen: $sum$details. Danke dir!"
            ReminderTone.FORMAL ->
                "Hallo $name, es sind noch $sum offen$details. " +
                    "Bitte überweise mir den Betrag in den nächsten Tagen. Vielen Dank!"
        }
    }

    private fun paymentLines(): String = listOfNotNull(
        payPalUrl?.let { "PayPal: $it" },
        iban?.let { if (holder.isBlank()) "IBAN: $it" else "IBAN: $it (${holder.trim()})" },
    ).joinToString("\n")

    private companion object {
        const val MAX_ITEMS = 3
    }
}
