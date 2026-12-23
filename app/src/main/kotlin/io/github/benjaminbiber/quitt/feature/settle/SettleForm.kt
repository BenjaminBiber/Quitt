package io.github.benjaminbiber.quitt.feature.settle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.feature.person.firstName
import io.github.benjaminbiber.quitt.ui.components.AmountKeyboard
import io.github.benjaminbiber.quitt.ui.components.AmountKeypad
import io.github.benjaminbiber.quitt.ui.components.DateDialog
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittChip
import io.github.benjaminbiber.quitt.ui.components.SegmentedChoice
import io.github.benjaminbiber.quitt.ui.components.spokenAmount
import io.github.benjaminbiber.quitt.ui.format.relativeDate

/** Eingabe der Rückzahlung: alles oder ein Teil, Zahlungsart, Datum. */
@Composable
internal fun SettleForm(
    input: SettleState.Input,
    actions: SettleActions,
    onButtonPositioned: (LayoutCoordinates) -> Unit,
) {
    val androidKeyboard = LocalNumberPad.current == NumberPad.ANDROID
    val title = if (input.balance.isPositive) R.string.settle_title_incoming else R.string.settle_title_outgoing
    PageScaffold(
        title = stringResource(title, firstName(input.name)),
        onBack = actions.back,
        bottomBar = { BookButton(input, actions.book, onButtonPositioned) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Box {
                Amount(input)
                if (input.partial && androidKeyboard) {
                    AmountKeyboard(input.amount, actions.type, Modifier.matchParentSize())
                }
            }
            Hint(input)
            if (input.others.isNotEmpty()) OthersSummary(input)
            if (input.balanceChanged) {
                Notice(stringResource(R.string.settle_balance_changed, input.open.format()))
            }
            if (input.othersChanged) Notice(stringResource(R.string.settle_others_changed))
            Spacer(Modifier.height(24.dp))
            SegmentedChoice(
                options = listOf(stringResource(R.string.settle_all), stringResource(R.string.settle_part)),
                selected = if (input.partial) 1 else 0,
                onSelect = { actions.selectPartial(it == 1) },
            )
            Spacer(Modifier.height(12.dp))
            Details(input, actions)
            if (input.partial && !androidKeyboard) {
                Spacer(Modifier.height(12.dp))
                AmountKeypad(onKey = actions.press)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Großer Betrag; wird kleiner, wenn er sonst nicht in die Breite passt. */
@Composable
private fun Amount(input: SettleState.Input) {
    val text = if (input.partial) {
        stringResource(R.string.settle_amount_typing, input.amount.display)
    } else {
        input.open.format()
    }
    val spoken = spokenAmount(input.paid, signed = false)
    val style = MaterialTheme.typography.displayLarge
    BasicText(
        text = text,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = spoken },
        style = style.copy(color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = style.fontSize),
    )
}

@Composable
private fun Hint(input: SettleState.Input) {
    val text = when {
        input.tooMuch -> stringResource(R.string.settle_hint_too_much, input.open.format())
        input.settles -> stringResource(R.string.settle_hint_all)
        else -> stringResource(R.string.settle_hint_remaining, input.remaining.format())
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (input.tooMuch) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun Notice(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Assertive },
    )
}

/** Zahlungsart, Datum und für wen noch gezahlt wird als Chips. */
@Composable
private fun Details(input: SettleState.Input, actions: SettleActions) {
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var pickOthers by rememberSaveable { mutableStateOf(false) }
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SettleMethod.entries.forEach { method ->
            QuittChip(
                text = stringResource(method.label),
                selected = input.method == method,
                onClick = { actions.toggleMethod(method) },
            )
        }
        QuittChip(
            text = relativeDate(input.date, input.today).replaceFirstChar { it.uppercase() },
            selected = false,
            onClick = { pickDate = true },
            leading = {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
            },
        )
        if (input.people.isNotEmpty()) {
            QuittChip(
                text = stringResource(R.string.settle_others),
                selected = input.others.isNotEmpty(),
                onClick = { pickOthers = true },
                leading = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
    }
    if (pickOthers) SettleOthersSheet(input, actions, onDismiss = { pickOthers = false })
    if (pickDate) {
        DateDialog(
            date = input.date,
            onDate = {
                pickDate = false
                actions.selectDate(it)
            },
            onDismiss = { pickDate = false },
            latest = input.today,
        )
    }
}

@Composable
private fun BookButton(
    input: SettleState.Input,
    onBook: (String, String) -> Unit,
    onPositioned: (LayoutCoordinates) -> Unit,
) {
    val entryTitle = stringResource(input.method?.label ?: R.string.settle_entry_title)
    // „Bar über Lena“: So ist bei Jonas später zu sehen, von wem das Geld kam.
    val titleForOthers = stringResource(R.string.settle_entry_title_via, entryTitle, input.shortName(input.name))
    QuittButton(
        text = if (input.settles && input.others.isEmpty()) {
            stringResource(R.string.settle_book_all)
        } else {
            stringResource(R.string.settle_book_part, input.total.format())
        },
        onClick = { onBook(entryTitle, titleForOthers) },
        enabled = input.canBook,
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .onGloballyPositioned(onPositioned),
    )
}
