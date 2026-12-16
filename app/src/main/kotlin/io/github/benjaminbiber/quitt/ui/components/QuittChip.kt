package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme

/**
 * Auswahl-Chip: 38 dp sichtbar, 48 dp Berührungsfläche. Ausgewählt mit Rahmen auf
 * `surfaceContainerHigh`, sonst ruhig auf `surfaceContainer`. [leading] etwa für ein Icon (20 dp)
 * oder einen kleinen [PersonAvatar] (24 dp).
 */
@Composable
fun QuittChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    // Surface mit onClick legt die Berührungsfläche selbst auf 48 dp.
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = if (selected) scheme.surfaceContainerHigh else scheme.surfaceContainer,
        contentColor = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
        border = if (selected) BorderStroke(1.5.dp, scheme.onSurfaceVariant) else null,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .padding(start = if (leading != null) 8.dp else 13.dp, end = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            leading?.invoke()
            Text(text = text, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        }
    }
}

@Preview
@Composable
private fun QuittChipPreview() {
    QuittTheme(darkTheme = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuittChip("Essen", selected = true, onClick = {})
            QuittChip("Person", selected = false, onClick = {}, leading = {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            })
        }
    }
}
