package io.github.benjaminbiber.quitt.data.settings

/** Eigene Zahlungsdaten für Erinnerungen; leere Felder sind nicht angegeben. */
data class PaymentDetails(val holder: String = "", val iban: String = "", val payPalName: String = "") {
    companion object {
        val EMPTY = PaymentDetails()
    }
}
