package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import io.github.benjaminbiber.quitt.ui.theme.avatarBackground
import io.github.benjaminbiber.quitt.ui.theme.avatarInk

/**
 * Rundes Bild einer Person: das Kontaktfoto, sonst die Initialen auf einer von acht ruhigen Farben,
 * stabil aus dem Namen gewählt. Für TalkBack stumm, der Name steht immer daneben.
 */
@Composable
fun PersonAvatar(name: String, photoUri: String?, modifier: Modifier = Modifier, size: Dp = 46.dp) {
    // Die Initialen wachsen mit dem Kreis, nicht mit der Schriftgröße des Systems.
    val fontSize = with(LocalDensity.current) { (size * INITIALS_RATIO).toSp() }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(avatarBackground(name))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials(name),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.SemiBold,
            ),
            color = avatarInk,
            maxLines = 1,
        )
        if (photoUri != null) {
            AsyncImage(
                model = photoUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

private const val INITIALS_RATIO = 0.39f

/** „Lena Maurer“ → „LM“, „Lena“ → „L“, „Anna-Lena von Berg“ → „AB“. */
internal fun initials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when (words.size) {
        0 -> "?"
        1 -> words.first().first().uppercase()
        else -> words.first().first().uppercase() + words.last().first().uppercase()
    }
}

@Preview
@Composable
private fun PersonAvatarPreview() {
    QuittTheme(darkTheme = true) {
        Row {
            PersonAvatar("Lena Maurer", photoUri = null)
            PersonAvatar("Jonas Seidl", photoUri = null)
            PersonAvatar("Tom Kern", photoUri = null, size = 84.dp)
        }
    }
}
