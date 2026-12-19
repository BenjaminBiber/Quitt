package io.github.benjaminbiber.quitt.feature.loan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.loan.LoanPeriod
import io.github.benjaminbiber.quitt.core.loan.LoanTerm
import io.github.benjaminbiber.quitt.ui.components.DateDialog
import io.github.benjaminbiber.quitt.ui.components.QuittChip
import io.github.benjaminbiber.quitt.ui.format.LoanText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * „Ohne Frist“, feste Fristen und „Bis …“ mit Kalender, darunter der Tag, der daraus folgt. Feste Fristen rechnen ab
 * dem Tag des Verleihens.
 */
@Composable
internal fun LoanTermChoice(draft: LoanDraft, today: LocalDate, onTerm: (LoanTerm) -> Unit) {
    var pickDate by rememberSaveable { mutableStateOf(false) }
    val term = draft.term
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuittChip(
            text = stringResource(R.string.loan_term_open),
            selected = term == LoanTerm.Open,
            onClick = { onTerm(LoanTerm.Open) },
        )
        LoanPeriod.entries.forEach { period ->
            QuittChip(
                text = stringResource(period.label),
                selected = term == LoanTerm.For(period),
                onClick = { onTerm(LoanTerm.For(period)) },
            )
        }
        QuittChip(
            text = if (term is LoanTerm.Until) {
                stringResource(R.string.loan_term_until_date, LoanText.shortDate(term.date, today))
            } else {
                stringResource(R.string.loan_term_until)
            },
            selected = term is LoanTerm.Until,
            onClick = { pickDate = true },
        )
    }
    DueHint(draft, today)
    if (pickDate) {
        DateDialog(
            date = draft.dueOn ?: LoanPeriod.TWO_WEEKS.dueDate(draft.lentOn),
            onDate = {
                pickDate = false
                onTerm(LoanTerm.Until(it))
            },
            onDismiss = { pickDate = false },
            earliest = draft.lentOn,
        )
    }
}

/** „Zurück bis Mittwoch, 30. Dezember“; liegt der Tag vor dem Verleihen, steht dort, was nicht stimmt. */
@Composable
private fun DueHint(draft: LoanDraft, today: LocalDate) {
    val due = draft.dueOn ?: return
    val wrong = draft.problem == LoanProblem.DUE_BEFORE_LENT
    Text(
        text = if (wrong) {
            stringResource(R.string.loan_due_before_lent)
        } else {
            stringResource(R.string.loan_due_hint, longDate(due, today))
        },
        style = MaterialTheme.typography.bodyMedium,
        color = if (wrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp),
    )
}

/** „Mittwoch, 30. Dezember“, in einem anderen Jahr mit Jahreszahl. */
internal fun longDate(date: LocalDate, today: LocalDate, locale: Locale = Locale.GERMANY): String {
    val pattern = if (date.year == today.year) "EEEE, d. MMMM" else "EEEE, d. MMMM yyyy"
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}

private val LoanPeriod.label: Int
    get() = when (this) {
        LoanPeriod.ONE_WEEK -> R.string.loan_term_one_week
        LoanPeriod.TWO_WEEKS -> R.string.loan_term_two_weeks
        LoanPeriod.ONE_MONTH -> R.string.loan_term_one_month
        LoanPeriod.THREE_MONTHS -> R.string.loan_term_three_months
    }
