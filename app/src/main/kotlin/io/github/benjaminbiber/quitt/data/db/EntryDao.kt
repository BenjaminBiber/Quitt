package io.github.benjaminbiber.quitt.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    /** Neueste zuerst. */
    @Query("SELECT * FROM entries WHERE personId = :personId ORDER BY dateEpochDay DESC, id DESC")
    fun observeForPerson(personId: Long): Flow<List<EntryEntity>>

    /** Neueste zuerst, beide Grenzen einschließlich. */
    @Query(
        "SELECT * FROM entries WHERE dateEpochDay BETWEEN :fromEpochDay AND :toEpochDay " +
            "ORDER BY dateEpochDay DESC, id DESC",
    )
    fun observeBetween(fromEpochDay: Long, toEpochDay: Long): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun getById(id: Long): EntryEntity?

    /** Alle in einer Transaktion. */
    @Insert
    suspend fun insertAll(entries: List<EntryEntity>): List<Long>

    @Insert
    suspend fun insert(entry: EntryEntity): Long

    /** −1, wenn der Termin des Dauerauftrags schon gebucht ist. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOrIgnore(entry: EntryEntity): Long

    @Update
    suspend fun update(entry: EntryEntity)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}
