package io.github.benjaminbiber.quitt.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LoanDao {
    /** Zuletzt verliehen zuerst. */
    @Query("SELECT * FROM loans WHERE personId = :personId ORDER BY lentEpochDay DESC, id DESC")
    fun observeForPerson(personId: Long): Flow<List<LoanEntity>>

    /** Was noch nicht zurück ist, von allen Personen, am längsten weg zuerst. */
    @Query("SELECT * FROM loans WHERE returnedEpochDay IS NULL ORDER BY lentEpochDay, id")
    fun observeOpen(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE id = :id")
    suspend fun getById(id: Long): LoanEntity?

    @Query("SELECT photoUri FROM loans WHERE photoUri IS NOT NULL")
    suspend fun photoUris(): List<String>

    @Insert
    suspend fun insert(loan: LoanEntity): Long

    @Update
    suspend fun update(loan: LoanEntity)

    @Query("UPDATE loans SET returnedEpochDay = :epochDay WHERE id = :id")
    suspend fun setReturned(id: Long, epochDay: Long?)

    @Query("DELETE FROM loans WHERE id = :id")
    suspend fun deleteById(id: Long)
}
