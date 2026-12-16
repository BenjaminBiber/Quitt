package io.github.benjaminbiber.quitt.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/** Ganze Tabellen für Sicherung und Wiederherstellen. Nur innerhalb einer Transaktion aufrufen. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM persons ORDER BY id")
    suspend fun persons(): List<PersonEntity>

    @Query("SELECT * FROM entries ORDER BY id")
    suspend fun entries(): List<EntryEntity>

    @Query("SELECT * FROM standing_orders ORDER BY id")
    suspend fun standingOrders(): List<StandingOrderEntity>

    @Query("DELETE FROM persons")
    suspend fun deletePersons()

    @Query("DELETE FROM entries")
    suspend fun deleteEntries()

    @Query("DELETE FROM standing_orders")
    suspend fun deleteStandingOrders()

    @Insert
    suspend fun insertPersons(persons: List<PersonEntity>)

    @Insert
    suspend fun insertEntries(entries: List<EntryEntity>)

    @Insert
    suspend fun insertStandingOrders(orders: List<StandingOrderEntity>)
}
