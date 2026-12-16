package io.github.benjaminbiber.quitt.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Datum relativ zu heute: „heute“, „gestern“, der Wochentag innerhalb der letzten sieben Tage,
 * sonst „28. November“ und in einem anderen Jahr „28. November 2025“.
 */
object RelativeDate {
    private const val WEEK = 7L

    fun format(
        date: LocalDate,
        today: LocalDate,
        todayText: String,
        yesterdayText: String,
        locale: Locale = Locale.GERMANY,
    ): String {
        val daysAgo = ChronoUnit.DAYS.between(date, today)
        return when {
            daysAgo == 0L -> todayText
            daysAgo == 1L -> yesterdayText
            daysAgo in 2 until WEEK -> date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            date.year == today.year -> date.format(DateTimeFormatter.ofPattern("d. MMMM", locale))
            else -> date.format(DateTimeFormatter.ofPattern("d. MMMM yyyy", locale))
        }
    }

    /** „heute“ und „gestern“ stehen ohne „am“ im Satz, alles andere braucht es („am Samstag“). */
    fun isNamedDay(date: LocalDate, today: LocalDate): Boolean = ChronoUnit.DAYS.between(date, today) in 0..1
}

/** [RelativeDate.format] mit den Texten aus `strings_format.xml`. */
@Composable
fun relativeDate(date: LocalDate, today: LocalDate): String = RelativeDate.format(
    date = date,
    today = today,
    todayText = stringResource(R.string.format_today),
    yesterdayText = stringResource(R.string.format_yesterday),
)

/** Wie [relativeDate], aber im Satz: „gestern“, „am Samstag“, „am 1. Dezember“. */
@Composable
fun relativeDateInSentence(date: LocalDate, today: LocalDate): String {
    val text = relativeDate(date, today)
    return if (RelativeDate.isNamedDay(date, today)) text else stringResource(R.string.format_on_date, text)
}
