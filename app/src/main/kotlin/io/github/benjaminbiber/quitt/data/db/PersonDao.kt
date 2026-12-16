package io.github.benjaminbiber.quitt.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Saldo und letzte Buchung in einer Abfrage. Der Saldo wird nie gespeichert, sondern immer
 * aus den Buchungen summiert. Die letzte Buchung ist die mit dem spätesten Datum, bei Gleichstand
 * die zuletzt angelegte.
 */
private const val BALANCE_SELECT = """
    SELECT p.*,
        COALESCE(SUM(e.amountCents), 0) AS balanceCents,
        COUNT(e.id) AS entryCount,
        latest.title AS lastEntryTitle,
        latest.dateEpochDay AS lastEntryEpochDay
    FROM persons AS p
    LEFT JOIN entries AS e ON e.personId = p.id
    LEFT JOIN entries AS latest ON latest.id = (
        SELECT l.id FROM entries AS l
        WHERE l.personId = p.id
        ORDER BY l.dateEpochDay DESC, l.id DESC
        LIMIT 1
    )
"""

@Dao
interface PersonDao {
    @Query(
        "$BALANCE_SELECT WHERE :includeArchived OR p.archived = 0 GROUP BY p.id ORDER BY p.name COLLATE NOCASE, p.id",
    )
    fun observeBalances(includeArchived: Boolean): Flow<List<PersonBalanceRow>>

    @Query("$BALANCE_SELECT WHERE p.id = :id GROUP BY p.id")
    fun observeBalance(id: Long): Flow<PersonBalanceRow?>

    @Query("SELECT * FROM persons WHERE id = :id")
    suspend fun getById(id: Long): PersonEntity?

    @Query("SELECT * FROM persons WHERE contactLookupKey = :lookupKey")
    suspend fun getByLookupKey(lookupKey: String): PersonEntity?

    @Query("SELECT photoUri FROM persons WHERE photoUri IS NOT NULL")
    suspend fun photoUris(): List<String>

    @Insert
    suspend fun insert(person: PersonEntity): Long

    @Update
    suspend fun update(person: PersonEntity)

    @Query("DELETE FROM persons WHERE id = :id")
    suspend fun deleteById(id: Long)
}
