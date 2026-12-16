package io.github.benjaminbiber.quitt.core.money

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MoneyParserTest {
    @Test
    fun `liest gueltige Schreibweisen`() {
        assertThat(MoneyParser.parse("12")).isEqualTo(Money(1200))
        assertThat(MoneyParser.parse("12,5")).isEqualTo(Money(1250))
        assertThat(MoneyParser.parse("12.50")).isEqualTo(Money(1250))
        assertThat(MoneyParser.parse("1.234,56 €")).isEqualTo(Money(123_456))
        assertThat(MoneyParser.parse("1.234")).isEqualTo(Money(123_400))
    }

    @Test
    fun `lehnt ungueltige Texte ab`() {
        listOf("", "abc", "-5", "1,234").forEach { assertThat(MoneyParser.parse(it)).isNull() }
    }
}
