package io.github.benjaminbiber.quitt.data.db

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import java.io.File
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Baut die Datei so, wie eine ältere Version sie hinterlässt; beim Öffnen prüft Room das Ergebnis der Migration. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class QuittDatabaseMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    private fun createVersion(version: Int, fill: (SQLiteDatabase) -> Unit) {
        val path = "schemas/${QuittDatabase::class.java.name}/$version.json"
        val schema = Json.parseToJsonElement(File(path).readText()).jsonObject.getValue("database").jsonObject
        val file = context.getDatabasePath(NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema.getValue("entities").jsonArray.map { it.jsonObject }.forEach { entity ->
                val table = entity.getValue("tableName").jsonPrimitive.content
                val indices = entity["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
                (listOf(entity) + indices).forEach {
                    db.execSQL(it.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            schema.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            fill(db)
            db.version = version
        }
    }

    @Test
    fun `Version 1 behält Personen und Buchungen, kein Name gilt als selbst vergeben`() = runTest {
        createVersion(1) { db ->
            db.execSQL(
                "INSERT INTO persons (id, name, contactLookupKey, photoUri, phone, archived, createdAt) " +
                    "VALUES (7, 'Lena Maurer', 'lena', 'content://fotos/lena', '0151 2345678', 1, 1000)",
            )
            db.execSQL(
                "INSERT INTO entries (id, personId, kind, amountCents, title, category, dateEpochDay, createdAt) " +
                    "VALUES (3, 7, 'EXPENSE', 1234, 'Pizza', 'FOOD', 20803, 1000)",
            )
        }

        val db = Room.databaseBuilder(context, QuittDatabase::class.java, NAME).build()
        try {
            assertThat(db.personDao().getById(7)).isEqualTo(
                PersonEntity(
                    id = 7,
                    name = "Lena Maurer",
                    contactLookupKey = "lena",
                    photoUri = "content://fotos/lena",
                    phone = "0151 2345678",
                    archived = true,
                    createdAt = 1000,
                    nameEdited = false,
                ),
            )
            assertThat(db.backupDao().entries().single().amountCents).isEqualTo(1234)
        } finally {
            db.close()
        }
    }

    @Test
    fun `Version 2 bekommt eine leere Tabelle für Ausgeliehenes`() = runTest {
        createVersion(2) { db ->
            db.execSQL(
                "INSERT INTO persons (id, name, contactLookupKey, photoUri, phone, archived, createdAt, nameEdited) " +
                    "VALUES (7, 'Lena Maurer', NULL, NULL, NULL, 0, 1000, 0)",
            )
        }

        val db = Room.databaseBuilder(context, QuittDatabase::class.java, NAME).build()
        try {
            assertThat(db.personDao().getById(7)?.name).isEqualTo("Lena Maurer")
            assertThat(db.backupDao().loans()).isEmpty()
            db.loanDao().insert(
                LoanEntity(
                    personId = 7,
                    direction = LoanDirection.LENT,
                    title = "Bohrmaschine",
                    reason = "",
                    photoUri = null,
                    lentEpochDay = 20803,
                    dueEpochDay = null,
                    returnedEpochDay = null,
                    createdAt = 1000,
                ),
            )
            assertThat(db.backupDao().loans().single().title).isEqualTo("Bohrmaschine")
        } finally {
            db.close()
        }
    }

    @Test
    fun `Version 3 behält alle Buchungen und bekommt eine leere Tabelle für Anschaffungen`() = runTest {
        createVersion(3) { db ->
            db.execSQL(
                "INSERT INTO persons (id, name, contactLookupKey, photoUri, phone, archived, createdAt, nameEdited) " +
                    "VALUES (7, 'Lena Maurer', NULL, NULL, NULL, 0, 1000, 0)",
            )
            db.execSQL(
                "INSERT INTO entries (id, personId, kind, amountCents, title, category, dateEpochDay, splitGroupId, " +
                    "splitTotalCents, splitPartyCount, createdAt) " +
                    "VALUES (3, 7, 'EXPENSE', 1234, 'Pizza', 'FOOD', 20803, 'g', 2468, 2, 1000)",
            )
        }

        val db = Room.databaseBuilder(context, QuittDatabase::class.java, NAME).build()
        try {
            val entry = EntryEntity(
                id = 3,
                personId = 7,
                kind = EntryKind.EXPENSE,
                amountCents = 1234,
                title = "Pizza",
                category = Category.FOOD,
                dateEpochDay = 20803,
                splitGroupId = "g",
                splitTotalCents = 2468,
                splitPartyCount = 2,
                standingOrderId = null,
                occurrenceEpochDay = null,
                createdAt = 1000,
                purchaseId = null,
            )
            assertThat(db.backupDao().entries()).containsExactly(entry)
            assertThat(db.backupDao().purchases()).isEmpty()
            val purchase = db.purchaseDao().insert(PurchaseEntity(0, 9000, "Drucker", Category.HOME, 20803, 1000))
            db.entryDao().insert(entry.copy(id = 4, purchaseId = purchase))
            db.purchaseDao().deleteById(purchase)
            assertThat(db.entryDao().getById(4)).isEqualTo(entry.copy(id = 4))
        } finally {
            db.close()
        }
    }

    @Test
    fun `Version 4 behält Anschaffungen und bekommt eine leere Tabelle für Positionen`() = runTest {
        createVersion(4) { db ->
            db.execSQL(
                "INSERT INTO purchases (id, amountCents, title, category, dateEpochDay, createdAt) " +
                    "VALUES (2, 9000, 'Drucker', 'HOME', 20803, 1000)",
            )
        }

        val db = Room.databaseBuilder(context, QuittDatabase::class.java, NAME).build()
        try {
            assertThat(db.backupDao().purchases())
                .containsExactly(PurchaseEntity(2, 9000, "Drucker", Category.HOME, 20803, 1000))
            assertThat(db.backupDao().purchaseItems()).isEmpty()
            db.purchaseDao().insertItem(PurchaseItemEntity(1, 2, 800, "Papier", 20803, 1000))
            db.purchaseDao().deleteById(2)
            assertThat(db.backupDao().purchaseItems()).isEmpty()
        } finally {
            db.close()
        }
    }

    private companion object {
        const val NAME = "migration.db"
    }
}
