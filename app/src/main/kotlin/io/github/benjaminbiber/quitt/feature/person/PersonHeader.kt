package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.ui.components.PersonAvatar
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle
import io.github.benjaminbiber.quitt.ui.components.RollingAmount
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

/** Links das Bild, rechts daneben Name und Saldo mit Richtung, darunter die Knöpfe „Quitt machen“ und „Erinnern“. */
@Composable
internal fun PersonHeader(
    person: PersonBalance,
    onSettle: () -> Unit,
    onRemind: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        if (isLargeFont()) {
            // Neben dem Bild bliebe bei großer Schrift zu wenig Platz für Name und Betrag.
            PersonAvatar(person.person.name, person.person.photoUri, size = AvatarSize)
            NameAndBalance(person, Modifier.padding(top = 12.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PersonAvatar(person.person.name, person.person.photoUri, size = AvatarSize)
                NameAndBalance(person, Modifier.weight(1f).padding(start = 16.dp))
            }
        }
        if (!person.balance.isZero) HeaderButtons(canRemind = person.balance.isPositive, onSettle, onRemind)
    }
}

@Composable
private fun NameAndBalance(person: PersonBalance, modifier: Modifier = Modifier) {
    val balance = person.balance
    val firstName = firstName(person.person.name)
    val color = when {
        balance.isPositive -> MaterialTheme.balanceColors.incomingText
        balance.isNegative -> MaterialTheme.balanceColors.outgoingText
        else -> MaterialTheme.colorScheme.onSurface
    }
    val direction = when {
        balance.isPositive -> stringResource(R.string.person_incoming, firstName)
        balance.isNegative -> stringResource(R.string.person_outgoing, firstName)
        else -> stringResource(R.string.person_settled)
    }
    Column(modifier) {
        Text(
            text = person.person.name,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (person.person.archived) {
            Text(
                text = stringResource(R.string.person_archived),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RollingAmount(balance, style = MaterialTheme.typography.displayMedium, color = color)
        Text(
            text = direction,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HeaderButtons(canRemind: Boolean, onSettle: () -> Unit, onRemind: () -> Unit) {
    val settle = @Composable { m: Modifier ->
        QuittButton(stringResource(R.string.person_settle), onSettle, m, icon = Icons.Rounded.Check)
    }
    val remind = @Composable { m: Modifier ->
        QuittButton(
            text = stringResource(R.string.person_remind),
            onClick = onRemind,
            modifier = m,
            icon = Icons.Rounded.NotificationsNone,
            style = QuittButtonStyle.Secondary,
        )
    }
    if (isLargeFont()) {
        // Ab 150 % Schrift untereinander, damit kein Wort bricht.
        Column(
            Modifier.fillMaxWidth().padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            settle(Modifier.fillMaxWidth())
            if (canRemind) remind(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            settle(Modifier.weight(1f))
            if (canRemind) remind(Modifier.weight(1f))
        }
    }
}

/** Ab 150 % Schriftgröße stehen Dinge untereinander statt nebeneinander. */
@Composable
internal fun isLargeFont(): Boolean = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

private const val LARGE_FONT_SCALE = 1.5f
private val AvatarSize = 84.dp

/** Erstes Wort des Namens. */
internal fun firstName(name: String): String = name.trim().split(Regex("\\s+")).first()
