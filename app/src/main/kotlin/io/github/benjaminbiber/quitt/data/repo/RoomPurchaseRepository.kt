package io.github.benjaminbiber.quitt.data.repo

import androidx.room.withTransaction
import io.github.benjaminbiber.quitt.data.db.PurchaseItemEntity
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.NewPurchaseItem
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseItemId
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class RoomPurchaseRepository(private val database: QuittDatabase, private val clock: Clock) : PurchaseRepository {
    private val dao = database.purchaseDao()

    override fun observeAll(): Flow<List<Purchase>> =
        combine(dao.observeAll(), dao.observeShares(), dao.observeItems()) { all, shares, items ->
            val sharesOf = shares.groupBy { it.purchaseId }
            val itemsOf = items.groupBy { it.purchaseId }
            all.map { it.toModel(sharesOf[it.id].orEmpty(), itemsOf[it.id].orEmpty()) }
        }

    override suspend fun get(id: PurchaseId): Purchase? = observeAll().first().find { it.id == id }

    override suspend fun add(purchase: NewPurchase): PurchaseId =
        PurchaseId(dao.insert(purchase.toEntity(clock.instant())))

    override suspend fun update(purchase: Purchase) = dao.update(purchase.toEntity())

    override suspend fun delete(id: PurchaseId) = dao.deleteById(id.value)

    override suspend fun addItem(id: PurchaseId, item: NewPurchaseItem): Boolean = database.withTransaction {
        val open = dao.getById(id.value) != null && !dao.isDistributed(id.value)
        if (open) dao.insertItem(item.toEntity(id, clock.instant()))
        open
    }

    override suspend fun updateItem(id: PurchaseItemId, item: NewPurchaseItem): Boolean = changeItem(id) { current ->
        dao.updateItem(
            current.copy(amountCents = item.amount.cents, title = item.title, dateEpochDay = item.date.toEpochDay()),
        )
    }

    override suspend fun deleteItem(id: PurchaseItemId): Boolean = changeItem(id) { dao.deleteItem(it.id) }

    private suspend fun changeItem(id: PurchaseItemId, change: suspend (PurchaseItemEntity) -> Unit): Boolean =
        database.withTransaction {
            val open = dao.getItem(id.value)?.takeUnless { dao.isDistributed(it.purchaseId) }
            if (open != null) change(open)
            open != null
        }
}
