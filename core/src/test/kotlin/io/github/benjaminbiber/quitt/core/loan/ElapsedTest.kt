package io.github.benjaminbiber.quitt.core.loan

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.loan.Elapsed.Scale
import java.time.LocalDate
import org.junit.Test

class ElapsedTest {
    private val today = LocalDate.of(2026, 12, 16)

    private fun daysAgo(days: Long) = Elapsed.between(today.minusDays(days), today)

    @Test
    fun `heute, gestern und die ersten zwei Wochen in Tagen`() {
        assertThat(daysAgo(0)).isEqualTo(Elapsed(0, Scale.DAYS))
        assertThat(daysAgo(1)).isEqualTo(Elapsed(1, Scale.DAYS))
        assertThat(daysAgo(13)).isEqualTo(Elapsed(13, Scale.DAYS))
    }

    @Test
    fun `danach abgerundete Wochen bis knapp zwei Monate`() {
        assertThat(daysAgo(14)).isEqualTo(Elapsed(2, Scale.WEEKS))
        assertThat(daysAgo(20)).isEqualTo(Elapsed(2, Scale.WEEKS))
        assertThat(daysAgo(21)).isEqualTo(Elapsed(3, Scale.WEEKS))
        assertThat(daysAgo(59)).isEqualTo(Elapsed(8, Scale.WEEKS))
    }

    @Test
    fun `dann Monate und ab einem Jahr Jahre`() {
        assertThat(daysAgo(60)).isEqualTo(Elapsed(1, Scale.MONTHS))
        assertThat(Elapsed.between(LocalDate.of(2026, 9, 16), today)).isEqualTo(Elapsed(3, Scale.MONTHS))
        assertThat(Elapsed.between(LocalDate.of(2025, 12, 17), today)).isEqualTo(Elapsed(11, Scale.MONTHS))
        assertThat(Elapsed.between(LocalDate.of(2025, 12, 16), today)).isEqualTo(Elapsed(1, Scale.YEARS))
        assertThat(Elapsed.between(LocalDate.of(2023, 1, 1), today)).isEqualTo(Elapsed(3, Scale.YEARS))
    }

    @Test
    fun `ein Tag in der Zukunft zählt als heute`() {
        assertThat(Elapsed.between(today.plusDays(3), today)).isEqualTo(Elapsed(0, Scale.DAYS))
    }
}
