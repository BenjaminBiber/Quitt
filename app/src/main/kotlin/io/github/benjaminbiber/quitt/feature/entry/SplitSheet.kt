package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.SegmentedChoice
import kotlinx.coroutines.launch

/** Blatt zum Teilen. Änderungen gelten sofort, „Fertig“ schließt nur. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SplitSheet(
    state: EntryEditorState,
    onChange: (EntryDraft.() -> EntryDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        SplitSheetContent(
            state = state,
            onChange = onChange,
            onDone = { scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() } },
        )
    }
}

@Composable
internal fun SplitSheetContent(
    state: EntryEditorState,
    onChange: (EntryDraft.() -> EntryDraft) -> Unit,
    onDone: () -> Unit,
) {
    val draft = state.draft
    val total = draft.amount.money
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = if (total.isPositive) {
                stringResource(R.string.entry_sheet_title, total.format())
            } else {
                stringResource(R.string.entry_sheet_title_no_amount)
            },
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        IncludePayerRow(state, onChange)
        // Ist nur einer beteiligt, gibt es nichts zu verteilen.
        if (draft.isShared) {
            SegmentedChoice(
                options = listOf(
                    stringResource(R.string.entry_sheet_equal),
                    stringResource(R.string.entry_sheet_shares),
                    stringResource(R.string.entry_sheet_exact),
                ),
                selected = draft.splitKind.ordinal,
                onSelect = { onChange { copy(splitKind = SplitKind.entries[it]) } },
            )
        }
        Column { draft.parties.forEach { SplitPartyRow(it, state, onChange) } }
        splitHint(draft)?.let { hint ->
            Text(
                text = hint,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        QuittButton(
            text = stringResource(R.string.entry_sheet_done),
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
        )
    }
}

/** „Mich mitrechnen“, hat Lena bezahlt „Lena mitrechnen“. */
@Composable
private fun IncludePayerRow(state: EntryEditorState, onChange: (EntryDraft.() -> EntryDraft) -> Unit) {
    val draft = state.draft
    val other = draft.persons.singleOrNull().takeIf { draft.paidByOther }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = draft.payerIncluded,
                role = Role.Switch,
                onValueChange = { onChange { copy(payerShare = it) } },
            )
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = if (other == null) {
                stringResource(R.string.entry_sheet_include_me)
            } else {
                stringResource(R.string.entry_sheet_include_other, state.shortName(other))
            },
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = draft.payerIncluded, onCheckedChange = null)
    }
}
