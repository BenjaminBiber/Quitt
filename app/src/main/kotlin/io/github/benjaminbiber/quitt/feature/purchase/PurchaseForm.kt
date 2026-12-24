package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.feature.entry.AmountInputField
import io.github.benjaminbiber.quitt.feature.entry.CategoryGrid
import io.github.benjaminbiber.quitt.feature.entry.DetailChips
import io.github.benjaminbiber.quitt.feature.entry.KeypadLayout
import io.github.benjaminbiber.quitt.feature.entry.TitleField
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import java.time.LocalDate

/**
 * Betrag, Titel und Datum, für eine Anschaffung mit [categories], für eine Position ohne. [hint] steht unter dem
 * Betrag, [button] auf dem Knopf unten.
 */
@Composable
internal fun PurchaseForm(
    draft: PurchaseDraft,
    today: LocalDate,
    hint: String,
    categories: Boolean,
    button: String,
    canSave: Boolean,
    onChange: (PurchaseDraft.() -> PurchaseDraft) -> Unit,
    onSave: () -> Unit,
) {
    var editTitle by rememberSaveable { mutableStateOf(false) }
    KeypadLayout(
        showKeypad = !editTitle && LocalNumberPad.current == NumberPad.QUITT,
        onKey = { key -> onChange { press(key) } },
        form = { modifier ->
            Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Box(Modifier.padding(horizontal = 20.dp)) {
                    AmountInputField(draft.amount, onAmount = { onChange { copy(amount = it) } })
                }
                Text(
                    text = hint,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                if (categories) CategoryGrid(draft.category, onSelect = { onChange { toggleCategory(it) } })
                if (editTitle) {
                    TitleField(
                        title = draft.title,
                        onTitle = { onChange { copy(title = it) } },
                        onDone = { editTitle = false },
                    )
                } else {
                    DetailChips(
                        title = draft.title,
                        date = draft.date,
                        today = today,
                        onEditTitle = { editTitle = true },
                        onDate = { onChange { copy(date = it) } },
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        },
        button = { SaveButton(button, canSave, onSave) },
    )
}

@Composable
private fun SaveButton(text: String, enabled: Boolean, onSave: () -> Unit) {
    val focus = LocalFocusManager.current
    QuittButton(
        text = text,
        onClick = {
            focus.clearFocus()
            onSave()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .heightIn(min = 58.dp),
        enabled = enabled,
    )
}
