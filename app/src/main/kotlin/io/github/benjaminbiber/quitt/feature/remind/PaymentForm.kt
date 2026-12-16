package io.github.benjaminbiber.quitt.feature.remind

import io.github.benjaminbiber.quitt.core.payment.Iban
import io.github.benjaminbiber.quitt.core.payment.PayPalLink
import io.github.benjaminbiber.quitt.data.settings.PaymentDetails

/** Eingaben der Seite „Zahlungsdaten“. Alles ist freiwillig; Fehler erscheinen erst nach „Speichern“. */
data class PaymentForm(
    val holder: String = "",
    val iban: String = "",
    val payPal: String = "",
    val showErrors: Boolean = false,
    /** „Einfügen“ hat in der Zwischenablage keine IBAN gefunden. */
    val pasteFailed: Boolean = false,
) {
    private val parsedIban = Iban.parse(iban)
    private val parsedPayPal = PayPalLink.parseName(payPal)

    private val holderMissing = holder.isBlank() && iban.isNotBlank()
    private val ibanInvalid = iban.isNotBlank() && parsedIban == null
    private val payPalInvalid = payPal.isNotBlank() && parsedPayPal == null

    val holderError: Boolean get() = showErrors && holderMissing
    val ibanError: Boolean get() = showErrors && ibanInvalid
    val payPalError: Boolean get() = showErrors && payPalInvalid

    fun withIban(text: String): PaymentForm = copy(iban = text, pasteFailed = false)

    /** Sucht die IBAN in kopiertem Text. Ohne Treffer bleibt stehen, was schon im Feld war. */
    fun withPastedIban(clipboard: String): PaymentForm =
        Iban.find(clipboard)?.let { withIban(it.formatted) } ?: copy(pasteFailed = true)

    /** Geprüfte Zahlungsdaten zum Speichern, `null` bei Fehlern. */
    fun toDetails(): PaymentDetails? = if (holderMissing || ibanInvalid || payPalInvalid) {
        null
    } else {
        PaymentDetails(holder.trim(), parsedIban?.value.orEmpty(), parsedPayPal.orEmpty())
    }

    companion object {
        fun of(details: PaymentDetails) = PaymentForm(
            holder = details.holder,
            iban = Iban.parse(details.iban)?.formatted ?: details.iban,
            payPal = details.payPalName,
        )
    }
}
