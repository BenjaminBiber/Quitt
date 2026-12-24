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

    @Insert
    suspend fun insert(purchase: PurchaseEntity): Long

    @Update
    suspend fun update(purchase: PurchaseEntity)

    @Query("DELETE FROM purchases WHERE id = :id")
    suspend fun deleteById(id: Long)
}
