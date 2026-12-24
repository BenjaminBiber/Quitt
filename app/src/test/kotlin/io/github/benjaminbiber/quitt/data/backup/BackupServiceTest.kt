package io.github.benjaminbiber.quitt.data.backup

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class BackupServiceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var sourceDb: QuittDatabase
    private lateinit var targetDb: QuittDatabase
    private lateinit var source: BackupTestData
    private lateinit var target: BackupTestData

    @Before
    fun setUp() {
        sourceDb = inMemoryDatabase()
        targetDb = inMemoryDatabase()
        source = BackupTestData(sourceDb, folder.root)
        target = BackupTestData(targetDb, folder.root)
    }

    @After
    fun tearDown() {
        sourceDb.close()
        targetDb.close()
    }

    private suspend fun BackupTestData.readValid(name: String) = (service.read(uri(name)) as BackupReading.Valid).file

    private suspend fun balances(data: BackupTestData) = data.data.persons.observeAll(includeArchived = true).first()

    @Test
    fun `Export und Import in eine leere Datenbank ergeben denselben Stand`() = runTest {
        source.insertEverything()

        source.service.export(source.uri("a.json"))
        target.service.restore(target.readValid("a.json"))

        assertThat(target.rows()).isEqualTo(source.rows())
        assertThat(target.rows()).hasSize(3 + 7 + 3 + 1 + 4 + 3 + 2 + 2 + 1)
        assertThat(target.purchases.observeAll().first()).isEqualTo(source.purchases.observeAll().first())
        assertThat(balances(target)).isEqualTo(balances(source))
        assertThat(target.data.orders.observeAll().first()).isEqualTo(source.data.orders.observeAll().first())
    }

    @Test
    fun `Fotos von Ausgeliehenem stecken in der Datei und liegen danach wieder im Speicher`() = runTest {
        source.insertEverything()

        source.service.export(source.uri("a.json"))
        val file = target.readValid("a.json")
        target.service.restore(file)

        assertThat(file.loans.mapNotNull { it.photo }).hasSize(2)
        val photos = targetDb.backupDao().loans().mapNotNull { it.photoUri }
        assertThat(photos).hasSize(2)
        photos.forEach { assertThat(target.photos.read(it)).isEqualTo(BackupTestData.PHOTO) }
    }

    @Test
    fun `fehlt ein Foto, bleibt die Leihe ohne Foto erhalten`() = runTest {
        source.insertEverything()
        source.photos.stored.clear()

        source.service.export(source.uri("a.json"))
        target.service.restore(target.readValid("a.json"))

        assertThat(targetDb.backupDao().loans()).hasSize(3)
        assertThat(targetDb.backupDao().loans().mapNotNull { it.photoUri }).isEmpty()
    }

    @Test
    fun `der Import ersetzt alles, was vorher da war`() = runTest {
        source.insertEverything()
        source.service.export(source.uri("a.json"))
        val other = target.data.persons.create("Anna Winter")
        target.data.entries.add(
            listOf(Fixtures.entry(other, 5_00, "Kaffee", BackupTestData.entry().category, Fixtures.today)),
        )

        target.service.restore(target.readValid("a.json"))

        assertThat(target.rows()).isEqualTo(source.rows())
    }

    @Test
    fun `nach dem Import wird nichts doppelt gebucht, nur Versäumtes nachgeholt`() = runTest {
        val fuel = source.insertEverything()
        // Eine automatische Buchung von Hand gelöscht: Sie darf auch nach dem Import nicht wiederkommen.
        val november = LocalDate.of(2026, 11, 15)
        val deleted = sourceDb.backupDao().entries()
            .single { it.standingOrderId == fuel.value && it.occurrenceEpochDay == november.toEpochDay() }
        sourceDb.entryDao().deleteById(deleted.id)
        source.service.export(source.uri("a.json"))

        // Einen Monat später eingespielt: Fällig ist nur der 15. Januar.
        val later = BackupTestData(targetDb, folder.root, Clock.offset(Fixtures.clock, Duration.ofDays(31)))
        later.service.restore(later.readValid("a.json"))
        later.data.processor.run()

        val dates = targetDb.backupDao().entries().filter { it.standingOrderId == fuel.value }
            .map { LocalDate.ofEpochDay(it.dateEpochDay) }
        assertThat(dates).containsExactly(
            LocalDate.of(2026, 10, 15),
            LocalDate.of(2026, 12, 15),
            LocalDate.of(2027, 1, 15),
        )
    }

    @Test
    fun `scheitert der Import mittendrin, bleibt der alte Stand vollständig`() = runTest {
        source.insertEverything()
        source.service.export(source.uri("a.json"))
        target.insertEverything()
        target.data.persons.create("Anna Winter")
        val before = target.rows()
        val file = target.readValid("a.json")
        // Die letzte Buchung scheitert: Da ist alles Alte schon gelöscht und fast alles Neue geschrieben.
        targetDb.openHelper.writableDatabase.execSQL(
            "CREATE TEMP TRIGGER fail BEFORE INSERT ON entries WHEN NEW.id = ${file.entries.last().id} " +
                "BEGIN SELECT RAISE(ABORT, 'Testfehler'); END",
        )

        try {
            target.service.restore(file)
            fail("Der Import hätte scheitern müssen")
        } catch (e: android.database.SQLException) {
            assertThat(e).hasMessageThat().contains("Testfehler")
        }

        assertThat(target.rows()).isEqualTo(before)
    }

    @Test
    fun `Lesen ändert nichts und nennt den Grund`() = runTest {
        target.insertEverything()
        val before = target.rows()
        target.file("kaputt.json").writeText("{\"format\":\"quitt-backup\",\"version\":1,\"persons\":[")
        target.file("fremd.json").writeText("{\"name\":\"etwas anderes\"}")
        target.file("neuer.json").writeText("{\"format\":\"quitt-backup\",\"version\":4}")
        target.file("gross.json").writeBytes(ByteArray(BackupDocuments.MAX_BYTES + 1))

        val problems = listOf("kaputt.json", "fremd.json", "neuer.json", "gross.json", "fehlt.json")
            .map { (target.service.read(target.uri(it)) as BackupReading.Rejected).problem }

        assertThat(problems).containsExactly(
            BackupProblem.DAMAGED,
            BackupProblem.NOT_A_BACKUP,
            BackupProblem.NEWER_VERSION,
            BackupProblem.TOO_LARGE,
            BackupProblem.UNREADABLE,
        ).inOrder()
        assertThat(target.rows()).isEqualTo(before)
    }

    @Test
    fun `beim Überschreiben bleibt kein Rest der alten Datei`() = runTest {
        source.insertEverything()
        source.file("a.json").writeText("x".repeat(500_000))

        source.service.export(source.uri("a.json"))

        assertThat(source.service.read(source.uri("a.json"))).isInstanceOf(BackupReading.Valid::class.java)
    }

    @Test
    fun `die CSV enthält alle Buchungen, auch archivierter Personen`() = runTest {
        source.insertEverything()

        source.service.exportCsv(source.uri("a.csv"))

        val lines = source.file("a.csv").readText().trimEnd().lines()
        assertThat(lines).hasSize(1 + sourceDb.backupDao().entries().size)
        assertThat(lines).contains("28.11.2026;\"Tom Kern\";\"Konzertkarte\";\"Freizeit\";\"Ausgabe\";-39,50")
    }
}
