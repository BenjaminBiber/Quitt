package io.github.benjaminbiber.quitt.feature.purchase

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.AmountInput
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** [PurchaseDraft] in einer Form, die als JSON im `SavedStateHandle` den Prozesstod übersteht. */
@Serializable
internal data class SavedPurchaseDraft(
    val epochDay: Long,
    val amount: String,
    val title: String,
    val category: Category?,
) {
    fun toDraft(): PurchaseDraft = PurchaseDraft(LocalDate.ofEpochDay(epochDay), AmountInput(amount), title, category)

    companion object {
        fun of(draft: PurchaseDraft): SavedPurchaseDraft =
            SavedPurchaseDraft(draft.date.toEpochDay(), draft.amount.digits, draft.title, draft.category)
    }
}
