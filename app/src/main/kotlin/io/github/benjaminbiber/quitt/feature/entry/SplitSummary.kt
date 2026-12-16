package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.sum

/** Die Aufteilung in einem Satz: „geteilt durch 3, je 20,80 €“, „nur Lena“, „Noch 3,20 € zu verteilen“. */
@Composable
internal fun splitSummary(state: EntryEditorState): String {
    val draft = state.draft
    if (draft.persons.isEmpty()) return stringResource(R.string.entry_split_no_person)
    splitHint(draft)?.let { return it }
    if (draft.isEach) return eachSummary(draft)
    val mine = draft.partOf(Party.Me)?.format()
    return when {
        !draft.isShared && draft.paidByOther -> stringResource(R.string.entry_split_only_me)
        !draft.isShared -> stringResource(R.string.entry_split_only, state.shortName(draft.persons.single()))
        draft.splitKind == SplitKind.EQUAL -> equalSummary(draft)
        draft.splitKind == SplitKind.SHARES ->
            if (mine == null) {
                stringResource(R.string.entry_split_shares)
            } else {
                stringResource(R.string.entry_split_shares_mine, mine)
            }
        mine == null -> stringResource(R.string.entry_split_exact)
        else -> stringResource(R.string.entry_split_exact_mine, mine)
    }
}

/** „für jede der 5 Personen“, mit Betrag „je Person, zusammen 82,50 €“. */
@Composable
private fun eachSummary(draft: EntryDraft): String = if (draft.parts.isEmpty()) {
    stringResource(R.string.entry_each, draft.persons.size)
} else {
    stringResource(R.string.entry_each_sum, draft.parts.sum().format())
}

/** Was an der Aufteilung nicht stimmt; `null`, wenn sie aufgeht. */
@Composable
internal fun splitHint(draft: EntryDraft): String? = when (val problem = draft.splitProblem ?: draft.problem) {
    is EntryProblem.Unbalanced ->
        if (problem.rest.isPositive) {
            stringResource(R.string.entry_split_missing, problem.rest.format())
        } else {
            stringResource(R.string.entry_split_excess, problem.rest.abs().format())
        }
    EntryProblem.NoShares -> stringResource(R.string.entry_split_no_shares)
    EntryProblem.NobodyOwes -> stringResource(R.string.entry_split_nobody)
    EntryProblem.RepeatEndsBeforeStart -> stringResource(R.string.entry_repeat_ends_before_start)
    EntryProblem.NoPerson, EntryProblem.NoAmount, null -> null
}

/** Geht es nicht glatt auf, steht „je rund“ mit dem kleineren Teil. */
@Composable
private fun equalSummary(draft: EntryDraft): String {
    val count = draft.parties.size
    val parts = draft.parts
    return when {
        parts.isEmpty() -> stringResource(R.string.entry_split_equal, count)
        parts.distinct().size == 1 -> stringResource(R.string.entry_split_equal_each, count, parts.first().format())
        else -> stringResource(R.string.entry_split_equal_about, count, parts.last().format())
    }
}
