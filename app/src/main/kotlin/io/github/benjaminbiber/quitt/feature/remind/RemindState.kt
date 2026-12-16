package io.github.benjaminbiber.quitt.feature.remind

import io.github.benjaminbiber.quitt.core.payment.GiroCode
import io.github.benjaminbiber.quitt.core.reminder.ReminderText

/** Was die Seite „Erinnern“ zeigt. */
sealed interface RemindState {
    data object Loading : RemindState

    /** Person gelöscht oder nichts mehr offen: zurück zur vorigen Seite. */
    data object Gone : RemindState

    data class Loaded(val reminder: ReminderText) : RemindState {
        /** Inhalt des GiroCodes, `null` ohne IBAN und Kontoinhaber. */
        val giroCode: String? = reminder.iban?.let { iban ->
            val purpose = listOf("Quitt", reminder.items).filter(String::isNotEmpty).joinToString(": ")
            GiroCode.content(reminder.holder, iban, reminder.amount, purpose)
        }
    }
}
