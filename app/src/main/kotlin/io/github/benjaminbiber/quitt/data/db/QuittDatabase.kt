package io.github.benjaminbiber.quitt.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Version 1 steckt in Quitt 0.1.0 und 0.1.1, Version 2 ergänzt `persons.nameEdited`, Version 3 die Tabelle `loans`,
 * Version 4 die Tabelle `purchases` und `entries.purchaseId`, Version 5 die Tabelle `purchase_items`.
 * Jede weitere Änderung braucht eine neue Version samt Migration und Test.
 */
@Database(
    entities = [
        PersonEntity::class,
        EntryEntity::class,
        StandingOrderEntity::class,
        LoanEntity::class,
        PurchaseEntity::class,
        PurchaseItemEntity::class,
    ],
    version = 5,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
@TypeConverters(Converters::class)
abstract class QuittDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao

    abstract fun entryDao(): EntryDao

    abstract fun standingOrderDao(): StandingOrderDao

    abstract fun loanDao(): LoanDao

    abstract fun purchaseDao(): PurchaseDao

    abstract fun backupDao(): BackupDao

    companion object {
        const val FILE_NAME = "quitt.db"
    }
}
