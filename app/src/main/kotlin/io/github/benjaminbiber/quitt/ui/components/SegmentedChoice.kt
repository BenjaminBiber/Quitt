package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme

/**
 * Umschalter zwischen wenigen gleichwertigen Möglichkeiten („Ich hab bezahlt“ / „Lena hat bezahlt“).
 * Die Auswahl ist quittengelb. Jede Möglichkeit ist über die ganze Höhe antippbar (mindestens 48 dp).
 */
@Composable
fun SegmentedChoice(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(MaterialTheme.shapes.medium)
            .background(scheme.surfaceContainer)
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, label ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(index) })
                    .padding(
                        start = if (index == 0) OUTER else INNER,
                        end = if (index == options.lastIndex) OUTER else INNER,
                        top = OUTER,
                        bottom = OUTER,
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .heightIn(min = 40.dp)
                        .clip(SegmentShape)
                        .background(if (isSelected) scheme.primary else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private val OUTER = 4.dp
private val INNER = 2.dp

/** Ecke des Knopfs (18) abzüglich des Innenabstands (4). */
private val SegmentShape = RoundedCornerShape(14.dp)

@Preview(widthDp = 392)
@Composable
private fun SegmentedChoicePreview() {
    QuittTheme(darkTheme = true) {
        SegmentedChoice(listOf("Ich hab bezahlt", "Lena hat bezahlt"), selected = 0, onSelect = {})
    }
}
