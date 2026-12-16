package io.github.benjaminbiber.quitt.feature.remind

import io.github.benjaminbiber.quitt.core.reminder.ReminderTone

/** Alles, was auf der Seite „Erinnern“ angetippt werden kann. */
data class RemindActions(
    val back: () -> Unit = {},
    val selectTone: (ReminderTone) -> Unit = {},
    val editText: (String) -> Unit = {},
    val resetText: () -> Unit = {},
    val setAttached: (Boolean) -> Unit = {},
    val editPayment: () -> Unit = {},
    val share: () -> Unit = {},
)
