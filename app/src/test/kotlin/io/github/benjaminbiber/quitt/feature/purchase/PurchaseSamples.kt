package io.github.benjaminbiber.quitt.feature.purchase

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseShare
import java.time.Instant

/** Erfundene Anschaffungen, heute = 16.12.2026. */
internal object PurchaseSamples {
    private val today = Fixtures.today

    private fun purchase(id: Long, cents: Long, title: String, category: Category, daysAgo: Long) =
        Purchase(PurchaseId(id), Money(cents), title, category, today.minusDays(daysAgo), Instant.EPOCH)

    val printer = purchase(1, 129_00, "Drucker", Category.HOME, daysAgo = 1)

    val raclette = purchase(3, 62_40, "Raclette-Abend", Category.FOOD, daysAgo = 12).copy(
        shares = listOf(PurchaseShare("Lena Maurer", Money(20_80)), PurchaseShare("Jonas Seidl", Money(20_80))),
    )

    val all = listOf(
        printer,
        purchase(2, 34_90, "Grillkohle und Anzünder für das Sommerfest", Category.GROCERIES, daysAgo = 6),
        raclette,
        purchase(4, 45_00, "Abschiedsgeschenk", Category.GIFT, daysAgo = 20)
            .copy(shares = listOf(PurchaseShare("Tom Kern", Money(22_50)))),
    )

    val list = PurchasesViewModel.buildState(all, today) as PurchasesState.Content

    val fresh = PurchaseEditorState(PurchaseDraft(date = today), today)

    val open = editing(printer)

    val distributed = editing(raclette)

    private fun editing(purchase: Purchase) =
        PurchaseEditorState(PurchaseDraft.of(purchase) { it.name }, today, editing = true, purchase = purchase)
}
