package io.github.benjaminbiber.quitt.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.data.model.BookingMode
import kotlinx.coroutines.flow.Flow

@Dao
interface StandingOrderDao {
    @Query("SELECT * FROM standing_orders ORDER BY id")
    fun observeAll(): Flow<List<StandingOrderEntity>>

    @Query("SELECT * FROM standing_orders WHERE personId = :personId ORDER BY id")
    fun observeForPerson(personId: Long): Flow<List<StandingOrderEntity>>

    @Query("SELECT * FROM standing_orders WHERE id = :id")
    suspend fun getById(id: Long): StandingOrderEntity?

    @Insert
    suspend fun insert(order: StandingOrderEntity): Long

    /** Ändert nur, was der Editor ändert. Pause und Wassermarke bleiben unberührt. */
    @Query(
        """
        UPDATE standing_orders SET personId = :personId, amountCents = :amountCents, title = :title,
            category = :category, frequency = :frequency, interval = :interval, startEpochDay = :startEpochDay,
            endKind = :endKind, endEpochDay = :endEpochDay, endCount = :endCount, mode = :mode
        WHERE id = :id
        """,
    )
    suspend fun updateDefinition(
        id: Long,
        personId: Long,
        amountCents: Long,
        title: String,
        category: Category,
        frequency: Frequency,
        interval: Int,
        startEpochDay: Long,
        endKind: RecurrenceEndKind,
        endEpochDay: Long?,
        endCount: Int?,
        mode: BookingMode,
    )

    @Query("DELETE FROM standing_orders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE standing_orders SET paused = 1 WHERE id = :id")
    suspend fun pause(id: Long)

    /** Hebt die Pause auf; die Wassermarke rückt mindestens auf [yesterdayEpochDay], nie zurück. */
    @Query(
        """
        UPDATE standing_orders SET paused = 0,
            processedUntilEpochDay = MAX(COALESCE(processedUntilEpochDay, :yesterdayEpochDay), :yesterdayEpochDay)
        WHERE id = :id
        """,
    )
    suspend fun resume(id: Long, yesterdayEpochDay: Long)

    /** Rückt die Wassermarke auf [epochDay] vor, nie zurück. */
    @Query(
        """
        UPDATE standing_orders SET processedUntilEpochDay = :epochDay
        WHERE id = :id AND (processedUntilEpochDay IS NULL OR processedUntilEpochDay < :epochDay)
        """,
    )
    suspend fun advanceProcessedUntil(id: Long, epochDay: Long)
}
