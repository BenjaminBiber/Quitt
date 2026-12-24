package io.github.benjaminbiber.quitt.feature.purchase

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.Purchase
import java.time.LocalDate

/** Was der Reiter „Anschaffungen“ zeigt. Während [Loading] bleibt die Seite leer, damit nichts aufblitzt. */
sealed interface PurchasesState {
    data object Loading : PurchasesState

    data object Empty : PurchasesState

    /** [openTotal] ist die Summe von [open]; beide Listen neueste zuerst. */
    data class Content(
        val openTotal: Money,
        val open: List<Purchase>,
        val distributed: List<Purchase>,
        val today: LocalDate,
    ) : PurchasesState
}
