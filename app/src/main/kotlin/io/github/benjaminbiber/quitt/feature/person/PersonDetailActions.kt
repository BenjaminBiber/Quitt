package io.github.benjaminbiber.quitt.feature.person

import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId

/** Alles, was auf der Seite „Person“ angetippt werden kann. */
data class PersonDetailActions(
    val back: () -> Unit = {},
    val settle: () -> Unit = {},
    val remind: () -> Unit = {},
    val addEntry: () -> Unit = {},
    val openEntry: (Entry) -> Unit = {},
    val openStandingOrder: (StandingOrderId) -> Unit = {},
    val deleteEntry: (EntryId) -> Unit = {},
    val undoDelete: () -> Unit = {},
    val dismissUndo: () -> Unit = {},
    val rename: (String) -> Unit = {},
    val toggleArchived: () -> Unit = {},
    val deletePerson: () -> Unit = {},
)
