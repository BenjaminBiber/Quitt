package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import kotlinx.coroutines.flow.Flow

/** Aufgeteilt wird über [EntryRepository.add] mit Buchungen, die auf die Anschaffung verweisen. */
interface PurchaseRepository {
    /** Offene und aufgeteilte, neueste zuerst. */
    fun observeAll(): Flow<List<Purchase>>

    suspend fun get(id: PurchaseId): Purchase?

    suspend fun add(purchase: NewPurchase): PurchaseId

    /** Ändert alles außer id, createdAt und den Anteilen; schon entstandene Buchungen bleiben, wie sie sind. */
    suspend fun update(purchase: Purchase)

    /** Buchungen aus dem Aufteilen bleiben erhalten. */
    suspend fun delete(id: PurchaseId)
}
