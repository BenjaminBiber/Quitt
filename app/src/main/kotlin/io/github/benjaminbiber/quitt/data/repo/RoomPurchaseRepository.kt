package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class RoomPurchaseRepository(database: QuittDatabase, private val clock: Clock) : PurchaseRepository {
    private val dao = database.purchaseDao()

    override fun observeAll(): Flow<List<Purchase>> =
        combine(dao.observeAll(), dao.observeShares().map { rows -> rows.groupBy { it.purchaseId } }) { all, shares ->
            all.map { it.toModel(shares[it.id].orEmpty()) }
        }

    override suspend fun get(id: PurchaseId): Purchase? =
        dao.getById(id.value)?.toModel(dao.observeShares().first().filter { it.purchaseId == id.value })

    override suspend fun add(purchase: NewPurchase): PurchaseId =
        PurchaseId(dao.insert(purchase.toEntity(clock.instant())))

    override suspend fun update(purchase: Purchase) = dao.update(purchase.toEntity())

    override suspend fun delete(id: PurchaseId) = dao.deleteById(id.value)
}
