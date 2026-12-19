package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.core.loan.LoanStatus
import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.ui.format.loanLine
import io.github.benjaminbiber.quitt.ui.format.loanTitle
import java.time.LocalDate

/**
 * Leihe in einer Liste: Bild, Titel und darunter, seit wann sie weg ist und bis wann sie zurück sein soll. Überfälliges
 * steht in der Fehlerfarbe, das Wort „überfällig“ sagt es auch ohne Farbe. Mit [personName] nennt die Zeile die
 * Person („bei Lena seit gestern“). [trailing] steht außerhalb der Fläche zum Antippen, etwa „Ist zurück“.
 */
@Composable
fun LoanRow(
    loan: Loan,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    personName: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val overdue = loan.status(today) is LoanStatus.Overdue
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick)
                .padding(start = 24.dp, end = if (trailing == null) 24.dp else 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LoanThumbnail(loan.photoUri)
            Column(Modifier.padding(start = 14.dp)) {
                Text(
                    text = loanTitle(loan),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = loanLine(loan, today, personName),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) scheme.error else scheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Row(Modifier.padding(end = 12.dp)) { trailing() }
        }
    }
}
