package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.ui.components.AmountKeyboard
import io.github.benjaminbiber.quitt.ui.components.AmountKeypad
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.spokenAmount
import kotlinx.coroutines.launch

private const val NBSP = ' '

/** Der Betrag groß; Antippen öffnet den Ziffernblock in einem Blatt. */
@Composable
internal fun AmountField(amount: AmountInput, onClick: () -> Unit) {
    val changeLabel = stringResource(R.string.standing_editor_amount_change)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = changeLabel, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AmountDisplay(amount)
        Text(
            text = stringResource(R.string.standing_editor_amount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AmountDisplay(amount: AmountInput) {
    val style = MaterialTheme.typography.displayMedium
    val spoken = spokenAmount(amount.money, signed = false)
    Text(
        text = "${amount.display.ifEmpty { "0" }}$NBSP${stringResource(R.string.standing_editor_currency)}",
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
        style = style,
        color = if (amount.digits.isEmpty()) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = style.fontSize),
    )
}

/** Blatt mit Betrag und Ziffernblock oder der Tastatur von Android; Eingaben gelten sofort, „Fertig“ schließt nur. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AmountSheet(
    amount: AmountInput,
    onKey: (AmountKey) -> Unit,
    onAmount: (AmountInput) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (LocalNumberPad.current == NumberPad.ANDROID) {
                Box {
                    AmountDisplay(amount)
                    AmountKeyboard(amount, onAmount, Modifier.matchParentSize())
                }
            } else {
                AmountDisplay(amount)
                AmountKeypad(onKey = onKey)
            }
            QuittButton(
                text = stringResource(R.string.standing_editor_amount_done),
                onClick = { scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() } },
                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
            )
        }
    }
}
