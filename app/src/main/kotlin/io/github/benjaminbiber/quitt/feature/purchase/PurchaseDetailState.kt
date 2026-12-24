package io.github.benjaminbiber.quitt.feature.purchase

import io.github.benjaminbiber.quitt.data.model.Purchase
import java.time.LocalDate

/** Was die Seite einer Anschaffung zeigt. [Gone]: gelöscht, die Seite schließt sich. */
sealed interface PurchaseDetailState {
    data object Loading : PurchaseDetailState

    data object Gone : PurchaseDetailState

    data class Content(val purchase: Purchase, val today: LocalDate) : PurchaseDetailState
}
