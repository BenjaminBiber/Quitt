package io.github.benjaminbiber.quitt.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.format.relativeDateInSentence
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import java.time.Instant
import java.time.LocalDate

/**
 * Zeile der Übersicht: Bild, Name, letzte Buchung („Netflix, am 1. Dezember“) und rechts der Saldo
 * mit „bekommst du“, „schuldest du“ oder „quitt“. TalkBack liest die Zeile als Ganzes.
 */
@Composable
fun PersonBalanceRow(person: PersonBalance, today: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val balance = person.balance
    val direction = when {
        balance.isPositive -> R.string.components_incoming
        balance.isNegative -> R.string.components_outgoing
        else -> R.string.components_settled
    }
    val title = person.lastEntryTitle
    val date = person.lastEntryDate
    val subtitle = when {
        title != null && date != null ->
            stringResource(R.string.components_last_entry, title, relativeDateInSentence(date, today))
        else -> title
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PersonAvatar(name = person.person.name, photoUri = person.person.photoUri)
        // Bei sehr großer Schrift steht der Betrag unter dem Namen, damit nichts mitten im Wort bricht.
        val stacked = LocalDensity.current.fontScale >= STACKED_FONT_SCALE
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person.person.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (stacked) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (stacked) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Balance(balance, direction, Alignment.Start)
                }
            }
        }
        if (!stacked) {
            Column(horizontalAlignment = Alignment.End) { Balance(balance, direction, Alignment.End) }
        }
    }
}

private const val STACKED_FONT_SCALE = 1.5f

@Composable
private fun Balance(balance: Money, @StringRes direction: Int, alignment: Alignment.Horizontal) {
    AmountText(amount = balance, style = rowAmountStyle())
    Text(
        text = stringResource(direction),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (alignment == Alignment.End) TextAlign.End else TextAlign.Start,
    )
}

/** Betrag am Zeilenende, überall gleich: Übersicht, Verlauf einer Person, Daueraufträge. */
@Composable
internal fun rowAmountStyle(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
    fontSize = 19.sp,
    lineHeight = 24.sp,
    fontWeight = FontWeight.Bold,
)

@Preview(widthDp = 392)
@Composable
private fun PersonBalanceRowPreview() {
    val person = Person(PersonId(1), "Lena Maurer", null, null, null, false, Instant.EPOCH)
    val today = LocalDate.of(2026, 12, 16)
    QuittTheme(darkTheme = true) {
        PersonBalanceRow(
            person = PersonBalance(person, Money.of(96, 40), 3, "Handyvertrag", today.minusDays(1)),
            today = today,
            onClick = {},
        )
    }
}
