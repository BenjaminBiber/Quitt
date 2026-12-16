package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.standing.PendingOccurrence
import io.github.benjaminbiber.quitt.ui.components.DateTile
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle
import io.github.benjaminbiber.quitt.ui.format.relativeDateInSentence
import java.time.LocalDate

/** Fläche für einen Termin, der auf eine Antwort wartet: „Tom schuldet dir heute 15,00 €“, Buchen, Überspringen. */
@Composable
internal fun PendingCard(
    occurrence: PendingOccurrence,
    today: LocalDate,
    onAnswer: (PendingOccurrence, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = StandingOrdersViewModel.firstName(occurrence.person.name)
    val amount = occurrence.order.amount
    val sentence = stringResource(
        if (amount.isNegative) R.string.standing_pending_i_owe else R.string.standing_pending_owes_me,
        name,
        relativeDateInSentence(occurrence.date, today),
        amount.abs().format(),
    )
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DateTile(occurrence.date, highlighted = true)
                Column(Modifier.padding(start = 14.dp)) {
                    Text(occurrence.order.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = sentence,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (occurrence.moreWaiting > 0) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.standing_pending_more,
                                occurrence.moreWaiting,
                                occurrence.moreWaiting,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            val book = @Composable { buttonModifier: Modifier ->
                QuittButton(
                    text = stringResource(R.string.standing_book),
                    onClick = { onAnswer(occurrence, true) },
                    modifier = buttonModifier,
                )
            }
            val skip = @Composable { buttonModifier: Modifier ->
                QuittButton(
                    text = stringResource(R.string.standing_skip),
                    onClick = { onAnswer(occurrence, false) },
                    modifier = buttonModifier,
                    style = QuittButtonStyle.Secondary,
                )
            }
            // Bei großer Schrift untereinander, damit „Überspringen“ nicht mitten im Wort umbricht.
            if (LocalDensity.current.fontScale >= STACKED_FONT_SCALE) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    book(Modifier.fillMaxWidth())
                    skip(Modifier.fillMaxWidth())
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    book(Modifier.weight(1f))
                    skip(Modifier.weight(1f))
                }
            }
        }
    }
}
