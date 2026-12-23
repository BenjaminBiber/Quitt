package io.github.benjaminbiber.quitt.feature.settle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.ui.components.AmountField
import io.github.benjaminbiber.quitt.ui.components.PersonAvatar
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import kotlinx.coroutines.launch

/** Unter dem eigenen Betrag: „+ 50,00 € für Jonas“ je Person und die Summe. */
@Composable
internal fun OthersSummary(input: SettleState.Input) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        input.others.forEach { other ->
            val name = input.shortName(other.name)
            Text(
                text = when {
                    other.tooMuch -> stringResource(R.string.settle_others_too_much, name, other.open.format())
                    !other.isValid -> stringResource(R.string.settle_others_no_amount, name)
                    else -> stringResource(R.string.settle_others_part, other.paid.format(), name)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = if (other.isValid) scheme.onBackground else scheme.error,
                textAlign = TextAlign.Center,
            )
        }
        if (input.canBook) {
            Text(
                text = stringResource(R.string.settle_others_total, input.total.format()),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onBackground,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Blatt „Für wen noch?“. Änderungen gelten sofort, „Fertig“ schließt nur. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettleOthersSheet(input: SettleState.Input, actions: SettleActions, onDismiss: () -> Unit) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        SettleOthersContent(
            input = input,
            actions = actions,
            onDone = { scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() } },
        )
    }
}

@Composable
internal fun SettleOthersContent(input: SettleState.Input, actions: SettleActions, onDone: () -> Unit) {
    val name = input.shortName(input.name)
    val title = if (input.balance.isPositive) {
        R.string.settle_others_title_incoming
    } else {
        R.string.settle_others_title_outgoing
    }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
        Text(
            text = stringResource(title, name),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 12.dp).semantics { heading() },
        )
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            input.people.forEach { OtherRow(it, input.shortName(it.name), actions) }
        }
        QuittButton(
            text = stringResource(R.string.settle_others_done),
            onClick = onDone,
            modifier = Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 58.dp),
        )
    }
}

/** Antippen nimmt die Person dazu; dann steht rechts der Betrag, leer gelassen gilt der ganze Saldo. */
@Composable
private fun OtherRow(other: SettleOther, name: String, actions: SettleActions) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .toggleable(
                    value = other.selected,
                    role = Role.Checkbox,
                    onValueChange = { actions.toggleOther(other.id) },
                )
                .heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Checkbox(checked = other.selected, onCheckedChange = null)
            PersonAvatar(other.name, other.photoUri, size = 36.dp)
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = otherHint(other),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (other.selected && !other.isValid) scheme.error else scheme.onSurfaceVariant,
                )
            }
        }
        if (other.selected) {
            AmountField(
                digits = other.amount.digits,
                onText = { actions.typeOther(other.id, it) },
                description = stringResource(R.string.settle_others_amount_for, name),
                placeholder = AmountInput.of(other.open).digits,
                isError = !other.isValid,
            )
        }
    }
}

@Composable
private fun otherHint(other: SettleOther): String = when {
    !other.selected -> stringResource(R.string.settle_others_open, other.open.format())
    other.tooMuch -> stringResource(R.string.settle_others_at_most, other.open.format())
    other.settles -> stringResource(R.string.settle_others_settled)
    else -> stringResource(R.string.settle_others_remaining, other.remaining.format())
}
