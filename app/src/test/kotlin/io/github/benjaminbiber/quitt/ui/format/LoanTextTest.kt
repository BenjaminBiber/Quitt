package io.github.benjaminbiber.quitt.ui.format

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.feature.loan.LoanSamples
import java.time.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class LoanTextTest {
    private val resources = ApplicationProvider.getApplicationContext<Application>().resources

    // Mittwoch
    private val today = LocalDate.of(2026, 12, 16)

    private fun line(
        lentOn: LocalDate,
        dueOn: LocalDate? = null,
        direction: LoanDirection = LoanDirection.LENT,
        personName: String? = null,
        returnedOn: LocalDate? = null,
    ) = LoanText.line(
        LoanSamples.loan(1, "Zelt", direction = direction, lentOn = lentOn, dueOn = dueOn, returnedOn = returnedOn),
        today,
        resources,
        personName,
    )

    @Test
    fun `seit wann es weg ist, in Tagen, Wochen, Monaten und Jahren`() {
        assertThat(line(today)).isEqualTo("verliehen seit heute")
        assertThat(line(today.minusDays(1))).isEqualTo("verliehen seit gestern")
        assertThat(line(today.minusDays(5))).isEqualTo("verliehen seit 5 Tagen")
        assertThat(line(today.minusDays(14))).isEqualTo("verliehen seit 2 Wochen")
        assertThat(line(today.minusDays(70))).isEqualTo("verliehen seit 2 Monaten")
        assertThat(line(today.minusYears(1))).isEqualTo("verliehen seit einem Jahr")
        assertThat(line(today.minusDays(3), direction = LoanDirection.BORROWED)).isEqualTo("geliehen seit 3 Tagen")
    }

    @Test
    fun `Frist, heute fällig und überfällig`() {
        assertThat(line(today.minusDays(2), dueOn = LocalDate.of(2026, 12, 30)))
            .isEqualTo("verliehen seit 2 Tagen, bis 30. Dez.")
        assertThat(line(today.minusDays(2), dueOn = LocalDate.of(2027, 1, 5)))
            .isEqualTo("verliehen seit 2 Tagen, bis 5. Jan. 2027")
        assertThat(line(today.minusDays(7), dueOn = today)).isEqualTo("verliehen seit 7 Tagen, kommt heute zurück")
        assertThat(line(today.minusDays(7), dueOn = today, direction = LoanDirection.BORROWED))
            .isEqualTo("geliehen seit 7 Tagen, heute zurückgeben")
        assertThat(line(today.minusDays(20), dueOn = today.minusDays(1)))
            .isEqualTo("verliehen seit 2 Wochen, 1 Tag überfällig")
    }

    @Test
    fun `mit Namen und zurückgegeben`() {
        assertThat(line(today.minusDays(21), personName = "Lena")).isEqualTo("bei Lena seit 3 Wochen")
        assertThat(line(today, direction = LoanDirection.BORROWED, personName = "Tom")).isEqualTo("von Tom seit heute")
        assertThat(line(today.minusDays(9), returnedOn = LocalDate.of(2026, 12, 3))).isEqualTo("zurück am 3. Dez.")
    }

    @Test
    fun `ohne Titel steht Ohne Titel da`() {
        assertThat(LoanText.title(LoanSamples.loan(1, " "), resources)).isEqualTo("Ohne Titel")
        assertThat(LoanText.title(LoanSamples.loan(1, "Zelt"), resources)).isEqualTo("Zelt")
    }
}
