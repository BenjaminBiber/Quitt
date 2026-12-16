package io.github.benjaminbiber.quitt.core.payment

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import org.junit.Assert.assertThrows
import org.junit.Test

class PayPalLinkTest {
    @Test
    fun `Link mit Betrag und Punkt`() {
        assertThat(PayPalLink.url("maxmuster", Money.of(96, 40))).isEqualTo("https://paypal.me/maxmuster/96.40EUR")
        assertThat(PayPalLink.url("maxmuster", Money.of(1234))).isEqualTo("https://paypal.me/maxmuster/1234.00EUR")
        assertThrows(IllegalArgumentException::class.java) { PayPalLink.url("max/muster", Money(1)) }
    }

    @Test
    fun `kürzt ganze Adressen auf den Namen`() {
        listOf(
            "MaxMuster1",
            " MaxMuster1 ",
            "paypal.me/MaxMuster1",
            "https://paypal.me/MaxMuster1/25EUR",
            "https://www.PayPal.me/MaxMuster1?locale=de",
            "https://www.paypal.com/paypalme/MaxMuster1",
        ).forEach { assertThat(PayPalLink.parseName(it)).isEqualTo("MaxMuster1") }
    }

    @Test
    fun `lehnt andere Zeichen, zu lange Namen und fremde Adressen ab`() {
        listOf("", "max muster", "max-muster", "mäx", "a".repeat(21), "https://paypal.me/", "https://example.org/max")
            .forEach { assertThat(PayPalLink.parseName(it)).isNull() }
        assertThat(PayPalLink.parseName("a".repeat(20))).isNotNull()
    }
}
