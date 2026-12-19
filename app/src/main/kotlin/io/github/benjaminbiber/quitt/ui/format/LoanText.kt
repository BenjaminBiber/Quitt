package io.github.benjaminbiber.quitt.ui.format

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.loan.Elapsed
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.loan.LoanStatus
import io.github.benjaminbiber.quitt.data.model.Loan
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Texte zu einer Leihe: „verliehen seit 3 Wochen, bis 30. Dez.“, mit [personName] „bei Lena seit gestern,
 * 2 Tage überfällig“, zurückgegeben „zurück am 3. Dez.“.
 */
object LoanText {
    fun title(loan: Loan, resources: Resources): String =
        loan.title.ifBlank { resources.getString(R.string.format_loan_untitled) }

    fun line(loan: Loan, today: LocalDate, resources: Resources, personName: String? = null): String {
        val status = loan.status(today)
        if (status is LoanStatus.Returned) {
            return resources.getString(R.string.format_loan_returned, shortDate(status.on, today))
        }
        val since = since(Elapsed.between(loan.lentOn, today), resources)
        val away = when {
            personName != null && loan.direction == LoanDirection.LENT ->
                resources.getString(R.string.format_loan_lent_to, personName, since)
            personName != null -> resources.getString(R.string.format_loan_borrowed_from, personName, since)
            loan.direction == LoanDirection.LENT -> resources.getString(R.string.format_loan_lent, since)
            else -> resources.getString(R.string.format_loan_borrowed, since)
        }
        val due = when (status) {
            is LoanStatus.DueIn -> {
                val date = shortDate(checkNotNull(loan.dueOn), today)
                resources.getString(R.string.format_loan_due, date)
            }
            LoanStatus.DueToday -> resources.getString(
                if (loan.direction == LoanDirection.LENT) {
                    R.string.format_loan_due_today
                } else {
                    R.string.format_loan_give_back_today
                },
            )
            is LoanStatus.Overdue ->
                resources.getQuantityString(R.plurals.format_loan_overdue, status.days, status.days)
            LoanStatus.NoTerm, is LoanStatus.Returned -> null
        }
        return if (due == null) away else resources.getString(R.string.format_loan_line, away, due)
    }

    /** „seit heute“, „seit gestern“, „seit 5 Tagen“, „seit 3 Wochen“, „seit einem Jahr“. */
    fun since(elapsed: Elapsed, resources: Resources): String {
        val n = elapsed.count
        return when (elapsed.scale) {
            Elapsed.Scale.DAYS -> when (n) {
                0 -> resources.getString(R.string.format_loan_since_today)
                1 -> resources.getString(R.string.format_loan_since_yesterday)
                else -> resources.getQuantityString(R.plurals.format_loan_since_days, n, n)
            }
            Elapsed.Scale.WEEKS -> resources.getQuantityString(R.plurals.format_loan_since_weeks, n, n)
            Elapsed.Scale.MONTHS -> resources.getQuantityString(R.plurals.format_loan_since_months, n, n)
            Elapsed.Scale.YEARS -> resources.getQuantityString(R.plurals.format_loan_since_years, n, n)
        }
    }

    /** „30. Dez.“, in einem anderen Jahr „5. Jan. 2027“. */
    fun shortDate(date: LocalDate, today: LocalDate, locale: Locale = Locale.GERMANY): String {
        val pattern = if (date.year == today.year) "d. MMM" else "d. MMM yyyy"
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}

/** [LoanText.title] mit den Texten aus `strings_format.xml`. */
@Composable
fun loanTitle(loan: Loan): String = LoanText.title(loan, LocalResources.current)

/** [LoanText.line] mit den Texten aus `strings_format.xml`. */
@Composable
fun loanLine(loan: Loan, today: LocalDate, personName: String? = null): String =
    LoanText.line(loan, today, LocalResources.current, personName)
