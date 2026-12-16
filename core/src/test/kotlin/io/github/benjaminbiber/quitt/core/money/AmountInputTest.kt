package io.github.benjaminbiber.quitt.core.money

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AmountInputTest {
    private fun type(vararg keys: AmountKey): AmountInput = keys.fold(AmountInput()) { input, key -> input.press(key) }

    private fun d(n: Int) = AmountKey.Digit(n)

    @Test
    fun `tippt zwoelf Komma fuenf`() {
        val input = type(d(1), d(2), AmountKey.Comma, d(5))
        assertThat(input.display).isEqualTo("12,5")
        assertThat(input.money).isEqualTo(Money(1250))
    }

    @Test
    fun `Komma zuerst ergibt null Komma`() {
        assertThat(type(AmountKey.Comma).display).isEqualTo("0,")
    }

    @Test
    fun `fuehrende Nullen fallen weg`() {
        val input = type(d(0), d(0), d(5))
        assertThat(input.display).isEqualTo("5")
        assertThat(input.money).isEqualTo(Money(500))
    }

    @Test
    fun `leere Eingabe zeigt null`() {
        assertThat(AmountInput().display).isEqualTo("0")
        assertThat(AmountInput().money).isEqualTo(Money.ZERO)
    }

    @Test
    fun `zu viele Stellen und zweites Komma aendern nichts`() {
        val cents = type(d(1), AmountKey.Comma, d(2), d(3))
        assertThat(cents.press(d(4))).isEqualTo(cents)
        assertThat(cents.press(AmountKey.Comma)).isEqualTo(cents)
        val sechs = type(d(1), d(2), d(3), d(4), d(5), d(6))
        assertThat(sechs.press(d(7))).isEqualTo(sechs)
        assertThat(sechs.press(AmountKey.Comma).money).isEqualTo(Money(12_345_600))
    }

    @Test
    fun `Loeschen und Leeren`() {
        val input = type(d(1), d(2), AmountKey.Comma, d(5))
        assertThat(input.press(AmountKey.Delete).display).isEqualTo("12,")
        assertThat(input.press(AmountKey.Clear)).isEqualTo(AmountInput())
        assertThat(AmountInput().press(AmountKey.Delete)).isEqualTo(AmountInput())
    }

    @Test
    fun `aus einem Betrag entsteht eine Eingabe ohne Vorzeichen`() {
        assertThat(AmountInput.of(Money(6_240)).display).isEqualTo("62,40")
        assertThat(AmountInput.of(Money(-3_905)).display).isEqualTo("39,05")
        assertThat(AmountInput.of(Money(1_200)).display).isEqualTo("12")
        assertThat(AmountInput.of(Money(5)).money).isEqualTo(Money(5))
        assertThat(AmountInput.of(Money.ZERO)).isEqualTo(AmountInput())
    }

    @Test
    fun `getippter Text folgt den Regeln der Tastatur`() {
        assertThat(AmountInput.typed("20.5").display).isEqualTo("20,5")
        assertThat(AmountInput.typed("1,234 €").display).isEqualTo("1,23")
        assertThat(AmountInput.typed("abc")).isEqualTo(AmountInput())
    }
}
