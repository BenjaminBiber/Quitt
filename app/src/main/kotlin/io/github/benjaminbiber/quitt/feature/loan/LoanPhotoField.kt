package io.github.benjaminbiber.quitt.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.feature.person.isLargeFont
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle

/**
 * Foto der Sache: ohne Foto „Foto aufnehmen“ und „Aus der Galerie“, mit Foto das Bild und ein Knopf zum Entfernen.
 * Ein anderes Foto heißt: entfernen und neu wählen.
 */
@Composable
internal fun LoanPhotoField(
    photoUri: String?,
    photo: PhotoState,
    onTake: () -> Unit,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when {
            photo == PhotoState.LOADING -> Loading()
            photoUri != null -> Photo(photoUri, onRemove)
            else -> PhotoButtons(onTake, onPick)
        }
        val problem = when (photo) {
            PhotoState.FAILED -> R.string.loan_photo_failed
            PhotoState.NO_APP -> R.string.loan_photo_no_app
            PhotoState.IDLE, PhotoState.LOADING -> null
        }
        if (problem != null) {
            Text(
                text = stringResource(problem),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun PhotoButtons(onTake: () -> Unit, onPick: () -> Unit) {
    val take = @Composable { modifier: Modifier ->
        QuittButton(
            text = stringResource(R.string.loan_photo_take),
            onClick = onTake,
            modifier = modifier,
            icon = Icons.Rounded.PhotoCamera,
            style = QuittButtonStyle.Secondary,
        )
    }
    val pick = @Composable { modifier: Modifier ->
        QuittButton(
            text = stringResource(R.string.loan_photo_pick),
            onClick = onPick,
            modifier = modifier,
            icon = Icons.Rounded.PhotoLibrary,
            style = QuittButtonStyle.Secondary,
        )
    }
    if (isLargeFont()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            take(Modifier.fillMaxWidth())
            pick(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            take(Modifier.weight(1f))
            pick(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Photo(photoUri: String, onRemove: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(PHOTO_HEIGHT)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        AsyncImage(
            model = photoUri,
            contentDescription = stringResource(R.string.loan_photo_description),
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.loan_photo_remove),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun Loading() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(PHOTO_HEIGHT)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = stringResource(R.string.loan_photo_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val PHOTO_HEIGHT = 200.dp
