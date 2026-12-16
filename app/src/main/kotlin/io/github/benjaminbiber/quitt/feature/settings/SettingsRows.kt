package io.github.benjaminbiber.quitt.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

/** Zeile, die etwas öffnet. */
@Composable
internal fun LinkRow(title: String, onClick: () -> Unit, detail: String? = null) {
    SettingsRow(
        title = title,
        detail = detail,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        trailing = {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

/** Die ganze Zeile schaltet, nicht nur der Schalter. */
@Composable
internal fun SwitchRow(
    title: String,
    detail: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingsRow(
        title = title,
        detail = detail,
        modifier = Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        trailing = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
    )
}

@Composable
internal fun ChoiceRow(title: String, selected: Boolean, onSelect: () -> Unit) {
    SettingsRow(
        title = title,
        detail = null,
        modifier = Modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect),
        trailing = {
            // Quittengelb auf hellem Grund wäre kaum zu sehen, deshalb der Textton der Quitte.
            val colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.balanceColors.incomingText)
            RadioButton(selected = selected, onClick = null, colors = colors)
        },
    )
}

@Composable
internal fun SettingsRow(
    title: String,
    detail: String?,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing()
    }
}
