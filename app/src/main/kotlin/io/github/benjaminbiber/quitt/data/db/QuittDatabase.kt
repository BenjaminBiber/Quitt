package io.github.benjaminbiber.quitt.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/** Version 1 ist mit dem Datenbank-Ticket fertig. Jede Änderung braucht Version 2 samt Migration und Test. */
@Database(
    entities = [PersonEntity::class, EntryEntity::class, StandingOrderEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class QuittDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao

    abstract fun entryDao(): EntryDao

    abstract fun standingOrderDao(): StandingOrderDao

    abstract fun backupDao(): BackupDao

    companion object {
        const val FILE_NAME = "quitt.db"
    }
}
