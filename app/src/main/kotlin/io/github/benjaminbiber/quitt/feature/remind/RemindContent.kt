package io.github.benjaminbiber.quitt.feature.remind

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.reminder.ReminderTone
import io.github.benjaminbiber.quitt.feature.person.isLargeFont
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle
import io.github.benjaminbiber.quitt.ui.components.QuittChip
import io.github.benjaminbiber.quitt.ui.components.SegmentedChoice
import io.github.benjaminbiber.quitt.ui.components.quittFieldColors

/** Zustandslose Seite „Erinnern“, auch für Bilder und Tests. [giroCode] ist das Bild zu `state.giroCode`. */
@Composable
fun RemindContent(
    state: RemindState,
    tone: ReminderTone,
    editedText: String?,
    attachGiroCode: Boolean,
    giroCode: Bitmap?,
    actions: RemindActions,
    modifier: Modifier = Modifier,
) {
    val loaded = state as? RemindState.Loaded
    val text = editedText ?: loaded?.reminder?.compose(tone).orEmpty()
    PageScaffold(
        title = stringResource(R.string.remind_title),
        onBack = actions.back,
        modifier = modifier,
        bottomBar = {
            QuittButton(
                text = stringResource(R.string.remind_share),
                onClick = actions.share,
                icon = Icons.Rounded.Share,
                enabled = loaded != null && text.isNotBlank(),
                modifier = Modifier
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
                    .fillMaxWidth()
                    .heightIn(min = 58.dp),
            )
        },
    ) { padding ->
        if (loaded == null) return@PageScaffold
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ToneChoice(tone, actions.selectTone)
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = actions.editText,
                    label = { Text(stringResource(R.string.remind_message, loaded.reminder.name)) },
                    shape = MaterialTheme.shapes.medium,
                    colors = quittFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (editedText != null) {
                    TextButton(onClick = actions.resetText, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.remind_reset), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (giroCode != null) {
                GiroCodePanel(loaded, giroCode, attachGiroCode, actions)
            } else {
                MissingPanel(loaded.reminder.name, actions.editPayment)
            }
        }
    }
}

@Composable
private fun ToneChoice(selected: ReminderTone, onSelect: (ReminderTone) -> Unit) {
    val labels = ReminderTone.entries.map { stringResource(it.label) }
    if (isLargeFont()) {
        // Nebeneinander würden die Wörter brechen.
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ReminderTone.entries.forEachIndexed { index, tone ->
                QuittChip(labels[index], selected = tone == selected, onClick = { onSelect(tone) })
            }
        }
    } else {
        SegmentedChoice(labels, selected.ordinal, onSelect = { onSelect(ReminderTone.entries[it]) })
    }
}

private val ReminderTone.label: Int
    get() = when (this) {
        ReminderTone.CASUAL -> R.string.remind_tone_casual
        ReminderTone.SHORT -> R.string.remind_tone_short
        ReminderTone.FORMAL -> R.string.remind_tone_formal
    }

@Composable
private fun GiroCodePanel(state: RemindState.Loaded, giroCode: Bitmap, attached: Boolean, actions: RemindActions) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        // Weiß in beiden Designs: Auf dunklem Grund finden Scanner den Code nicht.
        Surface(color = Color.White, shape = MaterialTheme.shapes.large) {
            Image(
                bitmap = remember(giroCode) { giroCode.asImageBitmap() },
                contentDescription = stringResource(
                    R.string.remind_qr_description,
                    state.reminder.amount.format(),
                    state.reminder.holder,
                ),
                modifier = Modifier.size(232.dp),
            )
        }
        Row(
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .toggleable(value = attached, role = Role.Switch, onValueChange = actions.setAttached)
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.remind_attach), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.remind_attach_hint, state.reminder.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = attached, onCheckedChange = null)
        }
        TextButton(onClick = actions.editPayment) {
            Text(stringResource(R.string.remind_edit_payment), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MissingPanel(name: String, onClick: () -> Unit) {
    QuittButton(
        text = stringResource(R.string.remind_missing, name),
        onClick = onClick,
        icon = Icons.Rounded.QrCode2,
        style = QuittButtonStyle.Secondary,
        modifier = Modifier.fillMaxWidth(),
    )
}
