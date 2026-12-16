package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

/** Knopf in Dialogen. Quittengelb wäre auf hellem Grund kaum zu lesen, deshalb der Textton der Quitte. */
@Composable
fun DialogButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.balanceColors.incomingText),
    ) { Text(text) }
}
