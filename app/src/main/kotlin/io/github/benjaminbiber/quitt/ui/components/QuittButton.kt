package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

/**
 * Knopf, mindestens 52 dp hoch, Ecken 18 dp. Für die Hauptaktion am unteren Rand mit
 * `Modifier.height(58.dp)` aufrufen. Wächst mit großer Schrift mit.
 */
@Composable
fun QuittButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: QuittButtonStyle = QuittButtonStyle.Primary,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = when (style) {
        QuittButtonStyle.Primary -> ButtonDefaults.buttonColors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
        )
        QuittButtonStyle.Secondary -> ButtonDefaults.buttonColors(
            containerColor = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
        )
        QuittButtonStyle.OnIncoming -> ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.balanceColors.onIncoming,
            contentColor = MaterialTheme.balanceColors.incoming,
        )
    }
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = colors,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun QuittButtonPreview() {
    QuittTheme(darkTheme = true) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            QuittButton("Quitt machen", onClick = {}, icon = Icons.Rounded.Check)
            QuittButton("Erinnern", onClick = {}, style = QuittButtonStyle.Secondary)
        }
    }
}
