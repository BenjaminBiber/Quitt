package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Zwei [AddButton] unten rechts über einer Liste: [secondary] links, der Hauptknopf [primary] rechts. Reicht die
 * Breite nicht, etwa bei großer Schrift, rutscht der Hauptknopf darunter und bleibt so am nächsten am Daumen.
 * [onHeight] meldet die Höhe, damit die Liste darunter am Ende genug Platz lässt.
 */
@Composable
fun AddButtons(
    secondary: @Composable () -> Unit,
    primary: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onHeight: (Dp) -> Unit = {},
) {
    val density = LocalDensity.current
    FlowRow(
        modifier = modifier.onSizeChanged { onHeight(with(density) { it.height.toDp() }) },
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        secondary()
        primary()
    }
}
