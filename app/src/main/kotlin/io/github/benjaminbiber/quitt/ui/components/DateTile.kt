package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Kalenderblatt mit Tag und Monat („16 Dez“) für Daueraufträge. [highlighted] färbt es quittengelb,
 * etwa für einen Termin, der auf eine Antwort wartet. TalkBack liest „16. Dezember“.
 */
@Composable
fun DateTile(date: LocalDate, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val background = if (highlighted) scheme.primary else scheme.surfaceContainerHigh
    val dayColor = if (highlighted) scheme.onPrimary else scheme.onSurface
    val monthColor = if (highlighted) scheme.onPrimary else scheme.onSurfaceVariant
    val spoken = date.format(DateTimeFormatter.ofPattern("d. MMMM", Locale.GERMANY))
    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 46.dp, minHeight = 50.dp)
            .clip(TileShape)
            .background(background)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 19.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = dayColor,
        )
        Text(
            text = date.month.getDisplayName(TextStyle.SHORT_STANDALONE, Locale.GERMANY).removeSuffix("."),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
            color = monthColor,
        )
    }
}

/** Zwischen Chip (12) und Knopf (18), wie in der Bildvorlage. */
private val TileShape = RoundedCornerShape(13.dp)

@Preview
@Composable
private fun DateTilePreview() {
    QuittTheme(darkTheme = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateTile(LocalDate.of(2026, 12, 16), highlighted = true)
            DateTile(LocalDate.of(2027, 3, 3))
        }
    }
}
