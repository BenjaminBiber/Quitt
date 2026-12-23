package io.github.benjaminbiber.quitt.feature.settle

import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.LocalDate

/** Alles, was auf der Seite „Quitt machen“ angetippt werden kann. */
data class SettleActions(
    val back: () -> Unit = {},
    val selectPartial: (Boolean) -> Unit = {},
    val press: (AmountKey) -> Unit = {},
    /** Ganze Eingabe von der Tastatur von Android. */
    val type: (AmountInput) -> Unit = {},
    val toggleMethod: (SettleMethod) -> Unit = {},
    val selectDate: (LocalDate) -> Unit = {},
    val toggleOther: (PersonId) -> Unit = {},
    val typeOther: (PersonId, String) -> Unit = { _, _ -> },
    /** Bucht mit diesem Titel; der zweite gilt für alle, für die mitgezahlt wird. */
    val book: (String, String) -> Unit = { _, _ -> },
)
