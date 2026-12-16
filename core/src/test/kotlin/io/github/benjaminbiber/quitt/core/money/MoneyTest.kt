package io.github.benjaminbiber.quitt.core.money

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class MoneyTest {
    @Test
    fun `rechnet exakt in Cent`() {
        val summe = List(3) { Money(10) }.sum()

        assertThat(summe).isEqualTo(Money(30))
        assertThat(Money.of(12, 50) - Money.of(20)).isEqualTo(Money(-750))
    }

    @Test
    fun `negative Euro ziehen die Cent ab`() {
        assertThat(Money.of(-3, 25)).isEqualTo(Money(-325))
    }

    @Test
    fun `formatiert deutsch mit Tausenderpunkt und Komma`() {
        assertThat(Money(123_456).format()).isEqualTo("1.234,56 €")
        assertThat(Money(-5).format()).isEqualTo("-0,05 €")
    }

    @Test
    fun `Ueberlauf wirft statt still falsch zu rechnen`() {
        assertThrows(ArithmeticException::class.java) { Money(Long.MAX_VALUE) + Money(1) }
    }
}
