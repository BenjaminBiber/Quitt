package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme

/**
 * Hauptknopf unten rechts über einer Liste („Anschreiben“, „Dauerauftrag“). Sieht aus wie [QuittButton], also ohne
 * Schatten; ist [expanded] falsch, etwa beim Scrollen, bleibt nur das [icon]. Mit [secondary] steht er zurückhaltend
 * neben dem Hauptknopf („Verleihen“ neben „Anschreiben“).
 */
@Composable
fun AddButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    icon: ImageVector = Icons.Rounded.Add,
    secondary: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    ExtendedFloatingActionButton(
        text = { Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)) },
        // Immer benannt: Material nimmt den Text aus der Ansage, auch solange er zu sehen ist.
        icon = { Icon(icon, contentDescription = text) },
        onClick = onClick,
        expanded = expanded,
        modifier = modifier.heightIn(min = 58.dp),
        shape = MaterialTheme.shapes.medium,
        containerColor = if (secondary) scheme.surfaceContainerHigh else scheme.primary,
        contentColor = if (secondary) scheme.onSurface else scheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
    )
}

@Preview
@Composable
private fun AddButtonPreview() {
    QuittTheme(darkTheme = true) { AddButton("Anschreiben", onClick = {}) }
}
