package io.github.benjaminbiber.quitt.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PurchaseDao {
    /** Neueste zuerst. */
    @Query("SELECT * FROM purchases ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<PurchaseEntity>>

    /** Die Anteile aller aufgeteilten Anschaffungen, in der Reihenfolge der Buchungen. */
    @Query(
        "SELECT entries.purchaseId AS purchaseId, persons.name AS personName, entries.amountCents AS amountCents " +
            "FROM entries JOIN persons ON persons.id = entries.personId " +
            "WHERE entries.purchaseId IS NOT NULL ORDER BY entries.id",
    )
    fun observeShares(): Flow<List<PurchaseShareRow>>

    @Query("SELECT * FROM purchases WHERE id = :id")
    suspend fun getById(id: Long): PurchaseEntity?

    /** Die Positionen aller Anschaffungen, älteste zuerst. */
    @Query("SELECT * FROM purchase_items ORDER BY dateEpochDay, id")
    fun observeItems(): Flow<List<PurchaseItemEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM entries WHERE purchaseId = :id)")
    suspend fun isDistributed(id: Long): Boolean

    @Query("SELECT * FROM purchase_items WHERE id = :id")
    suspend fun getItem(id: Long): PurchaseItemEntity?

    @Insert
    suspend fun insertItem(item: PurchaseItemEntity): Long

    @Update
    suspend fun updateItem(item: PurchaseItemEntity)

    @Query("DELETE FROM purchase_items WHERE id = :id")
    suspend fun deleteItem(id: Long)

    @Insert
    suspend fun insert(purchase: PurchaseEntity): Long

    @Update
    suspend fun update(purchase: PurchaseEntity)

    @Query("DELETE FROM purchases WHERE id = :id")
    suspend fun deleteById(id: Long)
}
