package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme

/**
 * Zifferntastatur 3 × 4 für Beträge. Jede Taste vibriert leicht; langer Druck auf Löschen sendet
 * [AmountKey.Clear].
 */
@Composable
fun AmountKeypad(onKey: (AmountKey) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KeyGap)) {
        KEY_ROWS.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KeyGap)) {
                row.forEach { key -> KeypadKey(key, onKey, Modifier.weight(1f)) }
            }
        }
    }
}

private val KeyGap = 8.dp
private val KeyHeight = 54.dp

private val KEY_ROWS: List<List<AmountKey>> = listOf(
    listOf(AmountKey.Digit(1), AmountKey.Digit(2), AmountKey.Digit(3)),
    listOf(AmountKey.Digit(4), AmountKey.Digit(5), AmountKey.Digit(6)),
    listOf(AmountKey.Digit(7), AmountKey.Digit(8), AmountKey.Digit(9)),
    listOf(AmountKey.Comma, AmountKey.Digit(0), AmountKey.Delete),
)

@Composable
private fun KeypadKey(key: AmountKey, onKey: (AmountKey) -> Unit, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    val description = when (key) {
        AmountKey.Comma -> stringResource(R.string.components_key_comma)
        AmountKey.Delete -> stringResource(R.string.components_key_delete)
        else -> null
    }
    val clearLabel = stringResource(R.string.components_key_clear)
    Box(
        modifier = modifier
            .heightIn(min = KeyHeight)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = if (key == AmountKey.Delete) clearLabel else null,
                onLongClick = if (key == AmountKey.Delete) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onKey(AmountKey.Clear)
                    }
                } else {
                    null
                },
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                    onKey(key)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (key) {
            AmountKey.Delete -> Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = description,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(26.dp),
            )
            else -> Text(
                text = if (key is AmountKey.Digit) key.value.toString() else ",",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = if (description !=
                    null
                ) {
                    Modifier.clearAndSetSemantics { contentDescription = description }
                } else {
                    Modifier
                },
            )
        }
    }
}

@Preview(widthDp = 392)
@Composable
private fun AmountKeypadPreview() {
    QuittTheme(darkTheme = true) {
        AmountKeypad(onKey = {})
    }
}
