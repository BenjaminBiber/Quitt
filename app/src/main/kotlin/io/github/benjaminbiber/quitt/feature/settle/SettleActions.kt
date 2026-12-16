package io.github.benjaminbiber.quitt.feature.settle

import io.github.benjaminbiber.quitt.core.money.AmountKey
import java.time.LocalDate

/** Alles, was auf der Seite „Quitt machen“ angetippt werden kann. */
data class SettleActions(
    val back: () -> Unit = {},
    val selectPartial: (Boolean) -> Unit = {},
    val press: (AmountKey) -> Unit = {},
    val toggleMethod: (SettleMethod) -> Unit = {},
    val selectDate: (LocalDate) -> Unit = {},
    /** Bucht mit diesem Titel. */
    val book: (String) -> Unit = {},
)
