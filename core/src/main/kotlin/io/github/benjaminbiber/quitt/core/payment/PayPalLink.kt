package io.github.benjaminbiber.quitt.core.payment

import io.github.benjaminbiber.quitt.core.money.Money

/** Links auf PayPal.me mit vorbelegtem Betrag. */
public object PayPalLink {
    private val address = Regex(
        "(?:https?://)?(?:www\\.)?(?:paypal\\.me|paypal\\.com/paypalme)/([^/?#]+).*",
        RegexOption.IGNORE_CASE,
    )
    private val validName = Regex("[A-Za-z0-9]{1,20}")

    /** Name aus einer Eingabe: der Name selbst oder eine ganze PayPal.me-Adresse. Ungültig: `null`. */
    public fun parseName(text: String): String? {
        val input = text.trim()
        val name = address.matchEntire(input)?.groupValues?.get(1) ?: input
        return name.takeIf(validName::matches)
    }

    /** `https://paypal.me/<name>/96.40EUR` */
    public fun url(name: String, amount: Money): String {
        require(validName.matches(name)) { "Kein gültiger PayPal.me-Name" }
        require(amount.isPositive) { "Betrag muss positiv sein: $amount" }
        return "https://paypal.me/$name/${amount.toDecimalString()}EUR"
    }
}
