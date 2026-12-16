package io.github.benjaminbiber.quitt.data.backup

import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.standing.StandingOrderNotifier
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import java.time.Clock
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Sichern, Wiederherstellen und CSV-Export (FR-52). Einstellungen und Zahlungsdaten gehören nicht dazu.
 *
 * Schreiben und Ersetzen laufen zu Ende, auch wenn die Seite inzwischen zu ist: Eine halbe Datei nützt niemandem.
 */
class BackupService @Inject constructor(
    private val database: QuittDatabase,
    private val documents: BackupDocuments,
    private val csv: CsvExporter,
    private val processor: StandingOrderProcessor,
    private val notifier: StandingOrderNotifier,
    private val clock: Clock,
) {
    private val dao = database.backupDao()

    /** Schreibt alle Daten nach [target]. Wirft, wenn das nicht gelingt. */
    suspend fun export(target: Uri) = withContext(Dispatchers.IO + NonCancellable) {
        val file = database.withTransaction {
            BackupFile(
                createdAt = clock.instant(),
                persons = dao.persons().map { it.toBackup() },
                entries = dao.entries().map { it.toBackup() },
                standingOrders = dao.standingOrders().map { it.toBackup() },
            )
        }
        documents.write(target, BackupCodec.encode(file))
    }

    /** Schreibt alle Buchungen als Tabelle nach [target]. Wirft, wenn das nicht gelingt. */
    suspend fun exportCsv(target: Uri) = withContext(Dispatchers.IO + NonCancellable) {
        val (persons, entries) = database.withTransaction { dao.persons() to dao.entries() }
        documents.write(target, csv.export(persons, entries))
    }

    /** Liest und prüft die ganze Datei, ändert nichts. */
    suspend fun read(source: Uri): BackupReading = withContext(Dispatchers.IO) {
        try {
            documents.read(source)?.let(BackupCodec::decode) ?: BackupReading.Rejected(BackupProblem.TOO_LARGE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Jeder Datei-Anbieter wirft anderes; für den Nutzer ist es dasselbe.
            Log.w(TAG, "Sicherung nicht lesbar", e)
            BackupReading.Rejected(BackupProblem.UNREADABLE)
        }
    }

    /**
     * Ersetzt alle Daten durch [file] und holt fällige Termine nach. Wirft, wenn das Ersetzen scheitert;
     * dann ist der alte Stand unverändert.
     */
    suspend fun restore(file: BackupFile) = withContext(Dispatchers.IO + NonCancellable) {
        var replaced = false
        try {
            val pending = processor.run(
                before = {
                    replaceAll(file)
                    replaced = true
                },
            )
            notifier.show(pending)
        } catch (e: Exception) {
            if (!replaced) throw e
            // Die Daten sind da; versäumte Termine holt der nächste Start nach.
            Log.w(TAG, "Daueraufträge nach dem Wiederherstellen nicht verarbeitet", e)
        }
    }

    private suspend fun replaceAll(file: BackupFile) = database.withTransaction {
        dao.deleteEntries()
        dao.deleteStandingOrders()
        dao.deletePersons()
        dao.insertPersons(file.persons.map { it.toEntity() })
        dao.insertStandingOrders(file.standingOrders.map { it.toEntity() })
        dao.insertEntries(file.entries.map { it.toEntity() })
    }

    private companion object {
        const val TAG = "Backup"
    }
}
