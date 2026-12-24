package io.github.benjaminbiber.quitt.feature.purchase

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.NewPurchaseItem
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.model.PurchaseItem
import java.time.LocalDate

/**
 * Was im Editor „Anschaffung“ oder „Position“ gerade eingegeben ist, ohne Android. Eine Position hat keine [category] und
 * braucht einen Betrag, einer Anschaffung genügt auch der Titel: Ihre Positionen können später kommen.
 */
data class PurchaseDraft(
    val date: LocalDate,
    val amount: AmountInput = AmountInput(),
    val title: String = "",
    val category: Category? = null,
) {
    val hasAmount: Boolean get() = amount.money.isPositive

    val isComplete: Boolean get() = hasAmount || title.isNotBlank()

    fun press(key: AmountKey): PurchaseDraft = copy(amount = amount.press(key))

    /** Nochmal dieselbe Kategorie hebt die Auswahl auf. */
    fun toggleCategory(value: Category): PurchaseDraft = copy(category = value.takeIf { it != category })

    /** Ohne Titel gilt der Name der Kategorie. */
    fun toNew(categoryName: (Category) -> String): NewPurchase {
        val category = category ?: Category.OTHER
        return NewPurchase(amount.money, title.trim().ifEmpty { categoryName(category) }, category, date)
    }

    /** Ändert alles Eingegebene; id, createdAt und die Anteile bleiben. */
    fun applyTo(purchase: Purchase, categoryName: (Category) -> String): Purchase {
        val new = toNew(categoryName)
        return purchase.copy(ownAmount = new.amount, title = new.title, category = new.category, date = new.date)
    }

    /** Ohne Titel gilt [fallback]. Nur aufrufen, wenn [hasAmount]. */
    fun toItem(fallback: String): NewPurchaseItem {
        check(hasAmount) { "Noch kein Betrag" }
        return NewPurchaseItem(amount.money, title.trim().ifEmpty { fallback }, date)
    }

    companion object {
        /** Der Titel [fallback] zählt als keiner. */
        fun of(item: PurchaseItem, fallback: String): PurchaseDraft = PurchaseDraft(
            date = item.date,
            amount = AmountInput.of(item.amount),
            title = item.title.takeUnless { it == fallback }.orEmpty(),
        )

        /** Ein Titel, der nur die Kategorie nennt, zählt als keiner. */
        fun of(purchase: Purchase, categoryName: (Category) -> String): PurchaseDraft = PurchaseDraft(
            date = purchase.date,
            amount = AmountInput.of(purchase.ownAmount),
            title = purchase.title.takeUnless { it == categoryName(purchase.category) }.orEmpty(),
            category = purchase.category,
        )
    }
}
