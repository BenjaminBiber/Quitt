package io.github.benjaminbiber.quitt.ui.format

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Rhythmus eines Dauerauftrags: „Jeden Monat am 15.“, „Alle 2 Wochen dienstags“, „Jedes Jahr am 3. März“.
 * Ein Start am 31. heißt „am letzten Tag“, weil die Termine dann auf den Monatsletzten fallen.
 */
object RecurrenceText {
    private const val LAST_DAY = 31

    fun format(recurrence: Recurrence, resources: Resources, locale: Locale = Locale.GERMANY): String {
        val start = recurrence.start
        val n = recurrence.interval
        val single = n == 1
        return when (recurrence.frequency) {
            Frequency.WEEKLY -> {
                val day = start.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
                if (single) {
                    resources.getString(R.string.format_recurrence_weekly, day)
                } else {
                    // „dienstags“
                    resources.getString(R.string.format_recurrence_weekly_interval, n, day.lowercase(locale) + "s")
                }
            }
            Frequency.MONTHLY -> when {
                start.dayOfMonth == LAST_DAY && single -> resources.getString(R.string.format_recurrence_monthly_last)
                start.dayOfMonth == LAST_DAY -> resources.getString(R.string.format_recurrence_monthly_last_interval, n)
                single -> resources.getString(R.string.format_recurrence_monthly, start.dayOfMonth)
                else -> resources.getString(R.string.format_recurrence_monthly_interval, n, start.dayOfMonth)
            }
            Frequency.YEARLY -> {
                val date = start.format(DateTimeFormatter.ofPattern("d. MMMM", locale))
                if (single) {
                    resources.getString(R.string.format_recurrence_yearly, date)
                } else {
                    resources.getString(R.string.format_recurrence_yearly_interval, n, date)
                }
            }
        }
    }
}

/** [RecurrenceText.format] mit den Texten der App. */
@Composable
fun recurrenceText(recurrence: Recurrence): String = RecurrenceText.format(recurrence, LocalResources.current)
