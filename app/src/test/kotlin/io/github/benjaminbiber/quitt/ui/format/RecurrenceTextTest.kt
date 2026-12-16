package io.github.benjaminbiber.quitt.ui.format

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import java.time.LocalDate
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecurrenceTextTest {
    private val resources = ApplicationProvider.getApplicationContext<android.content.Context>().resources

    private fun text(start: LocalDate, frequency: Frequency, interval: Int = 1) =
        RecurrenceText.format(Recurrence(start, frequency, interval), resources)

    @Test
    fun `monatlich mit Tag`() {
        assertThat(text(LocalDate.of(2026, 1, 15), Frequency.MONTHLY)).isEqualTo("Jeden Monat am 15.")
        assertThat(text(LocalDate.of(2026, 1, 15), Frequency.MONTHLY, 3)).isEqualTo("Alle 3 Monate am 15.")
    }

    @Test
    fun `Start am 31 heißt am letzten Tag`() {
        assertThat(text(LocalDate.of(2026, 1, 31), Frequency.MONTHLY)).isEqualTo("Jeden Monat am letzten Tag")
        assertThat(text(LocalDate.of(2026, 1, 31), Frequency.MONTHLY, 2))
            .isEqualTo("Alle 2 Monate am letzten Tag")
    }

    @Test
    fun `wöchentlich mit Wochentag`() {
        // 15.12.2026 ist ein Dienstag
        assertThat(text(LocalDate.of(2026, 12, 15), Frequency.WEEKLY)).isEqualTo("Jeden Dienstag")
        assertThat(text(LocalDate.of(2026, 12, 15), Frequency.WEEKLY, 2)).isEqualTo("Alle 2 Wochen dienstags")
    }

    @Test
    fun `jährlich mit Tag und Monat`() {
        assertThat(text(LocalDate.of(2026, 3, 3), Frequency.YEARLY)).isEqualTo("Jedes Jahr am 3. März")
        assertThat(text(LocalDate.of(2026, 3, 3), Frequency.YEARLY, 2)).isEqualTo("Alle 2 Jahre am 3. März")
    }
}
