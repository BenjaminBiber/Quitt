package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.db.PurchaseEntity
import io.github.benjaminbiber.quitt.data.db.PurchaseItemEntity
import io.github.benjaminbiber.quitt.data.db.PurchaseShareRow
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.NewPurchaseItem
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseItem
import io.github.benjaminbiber.quitt.data.model.PurchaseItemId
import io.github.benjaminbiber.quitt.data.model.PurchaseShare
import java.time.Instant
import java.time.LocalDate

internal fun PurchaseEntity.toModel(shares: List<PurchaseShareRow>, items: List<PurchaseItemEntity>): Purchase =
    Purchase(
        id = PurchaseId(id),
        ownAmount = Money(amountCents),
        title = title,
        category = category,
        date = LocalDate.ofEpochDay(dateEpochDay),
        createdAt = Instant.ofEpochMilli(createdAt),
        shares = shares.map { PurchaseShare(it.personName, Money(it.amountCents)) },
        items = items.map { it.toModel() },
    )

private fun PurchaseItemEntity.toModel(): PurchaseItem = PurchaseItem(
    id = PurchaseItemId(id),
    amount = Money(amountCents),
    title = title,
    date = LocalDate.ofEpochDay(dateEpochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
)

internal fun Purchase.toEntity(): PurchaseEntity = PurchaseEntity(
    id = id.value,
    amountCents = ownAmount.cents,
    title = title,
    category = category,
    dateEpochDay = date.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
)

internal fun NewPurchase.toEntity(createdAt: Instant): PurchaseEntity = PurchaseEntity(
    amountCents = amount.cents,
    title = title,
    category = category,
    dateEpochDay = date.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
)

internal fun NewPurchaseItem.toEntity(purchaseId: PurchaseId, createdAt: Instant): PurchaseItemEntity =
    PurchaseItemEntity(
        purchaseId = purchaseId.value,
        amountCents = amount.cents,
        title = title,
        dateEpochDay = date.toEpochDay(),
        createdAt = createdAt.toEpochMilli(),
    )
