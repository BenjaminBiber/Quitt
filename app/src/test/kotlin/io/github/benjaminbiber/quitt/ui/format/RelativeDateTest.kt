package io.github.benjaminbiber.quitt.ui.format

import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import org.junit.Test

class RelativeDateTest {
    // Mittwoch
    private val today = LocalDate.of(2026, 12, 16)

    private fun format(date: LocalDate) = RelativeDate.format(date, today, "heute", "gestern")

    @Test
    fun `heute und gestern als Wort`() {
        assertThat(format(today)).isEqualTo("heute")
        assertThat(format(today.minusDays(1))).isEqualTo("gestern")
    }

    @Test
    fun `innerhalb von sieben Tagen der Wochentag`() {
        assertThat(format(LocalDate.of(2026, 12, 12))).isEqualTo("Samstag")
        assertThat(format(today.minusDays(6))).isEqualTo("Donnerstag")
    }

    @Test
    fun `ab sieben Tagen Tag und Monat`() {
        assertThat(format(today.minusDays(7))).isEqualTo("9. Dezember")
        assertThat(format(LocalDate.of(2026, 11, 28))).isEqualTo("28. November")
        assertThat(format(LocalDate.of(2026, 1, 1))).isEqualTo("1. Januar")
    }

    @Test
    fun `anderes Jahr mit Jahreszahl`() {
        assertThat(format(LocalDate.of(2025, 12, 1))).isEqualTo("1. Dezember 2025")
    }

    @Test
    fun `Tage in der Zukunft als Datum`() {
        assertThat(format(today.plusDays(1))).isEqualTo("17. Dezember")
        assertThat(format(LocalDate.of(2027, 1, 3))).isEqualTo("3. Januar 2027")
    }

    @Test
    fun `nur heute und gestern stehen ohne am`() {
        assertThat(RelativeDate.isNamedDay(today, today)).isTrue()
        assertThat(RelativeDate.isNamedDay(today.minusDays(1), today)).isTrue()
        assertThat(RelativeDate.isNamedDay(today.minusDays(2), today)).isFalse()
        assertThat(RelativeDate.isNamedDay(today.plusDays(1), today)).isFalse()
    }
}
