package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.NewPurchaseItem
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseItemId
import kotlinx.coroutines.flow.Flow

/** Aufgeteilt wird über [EntryRepository.add] mit Buchungen, die auf die Anschaffung verweisen. */
interface PurchaseRepository {
    /** Offene und aufgeteilte, neueste zuerst. */
    fun observeAll(): Flow<List<Purchase>>

    suspend fun get(id: PurchaseId): Purchase?

    suspend fun add(purchase: NewPurchase): PurchaseId

    /** Ändert alles außer id, createdAt, Anteilen und Positionen; schon entstandene Buchungen bleiben, wie sie sind. */
    suspend fun update(purchase: Purchase)

    /** Mit allen Positionen. Buchungen aus dem Aufteilen bleiben erhalten. */
    suspend fun delete(id: PurchaseId)

    /**
     * Positionen ändern sich nur, solange die Anschaffung offen ist: Sonst passten die Buchungen nicht mehr zur Summe.
     * `false` heißt hier und bei [updateItem] und [deleteItem], dass sie aufgeteilt oder nicht mehr da ist.
     */
    suspend fun addItem(id: PurchaseId, item: NewPurchaseItem): Boolean

    suspend fun updateItem(id: PurchaseItemId, item: NewPurchaseItem): Boolean

    suspend fun deleteItem(id: PurchaseItemId): Boolean
}
