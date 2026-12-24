package io.github.benjaminbiber.quitt.feature.purchase

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.Purchase
import java.time.LocalDate

/** Was im Editor „Anschaffung“ gerade eingegeben ist, ohne Android. Pflicht ist nur der Betrag. */
data class PurchaseDraft(
    val date: LocalDate,
    val amount: AmountInput = AmountInput(),
    val title: String = "",
    val category: Category? = null,
) {
    val isComplete: Boolean get() = amount.money.isPositive

    fun press(key: AmountKey): PurchaseDraft = copy(amount = amount.press(key))

    /** Nochmal dieselbe Kategorie hebt die Auswahl auf. */
    fun toggleCategory(value: Category): PurchaseDraft = copy(category = value.takeIf { it != category })

    /** Ohne Titel gilt der Name der Kategorie. Nur aufrufen, wenn [isComplete]. */
    fun toNew(categoryName: (Category) -> String): NewPurchase {
        check(isComplete) { "Noch kein Betrag" }
        val category = category ?: Category.OTHER
        return NewPurchase(amount.money, title.trim().ifEmpty { categoryName(category) }, category, date)
    }

    /** Ändert alles Eingegebene; id, createdAt und die Anteile bleiben. */
    fun applyTo(purchase: Purchase, categoryName: (Category) -> String): Purchase {
        val new = toNew(categoryName)
        return purchase.copy(amount = new.amount, title = new.title, category = new.category, date = new.date)
    }

    companion object {
        /** Ein Titel, der nur die Kategorie nennt, zählt als keiner. */
        fun of(purchase: Purchase, categoryName: (Category) -> String): PurchaseDraft = PurchaseDraft(
            date = purchase.date,
            amount = AmountInput.of(purchase.amount),
            title = purchase.title.takeUnless { it == categoryName(purchase.category) }.orEmpty(),
            category = purchase.category,
        )
    }
}
