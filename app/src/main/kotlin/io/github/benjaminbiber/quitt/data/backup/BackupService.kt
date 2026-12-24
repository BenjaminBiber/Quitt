package io.github.benjaminbiber.quitt.data.backup

import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.loan.LoanPhotos
import io.github.benjaminbiber.quitt.standing.StandingOrderNotifier
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import java.io.IOException
import java.time.Clock
import java.util.Base64
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Sichern, Wiederherstellen und CSV-Export (FR-52). Anschaffungen und Ausgeliehenes samt Fotos gehören
 * dazu, Einstellungen und Zahlungsdaten nicht.
 *
 * Schreiben und Ersetzen laufen zu Ende, auch wenn die Seite inzwischen zu ist: Eine halbe Datei nützt niemandem.
 */
class BackupService @Inject constructor(
    private val database: QuittDatabase,
    private val documents: BackupDocuments,
    private val csv: CsvExporter,
    private val processor: StandingOrderProcessor,
    private val notifier: StandingOrderNotifier,
    private val photos: LoanPhotos,
    private val clock: Clock,
) {
    private val dao = database.backupDao()

    /**
     * Schreibt alle Daten nach [target]. Wirft, wenn das nicht gelingt oder die Datei zu groß würde, um sie wieder
     * einzulesen. Ein Foto, das fehlt, fehlt auch in der Sicherung.
     */
    suspend fun export(target: Uri) = withContext(Dispatchers.IO + NonCancellable) {
        val (file, loans) = database.withTransaction {
            val items = dao.purchaseItems().groupBy { it.purchaseId }
            BackupFile(
                createdAt = clock.instant(),
                persons = dao.persons().map { it.toBackup() },
                entries = dao.entries().map { it.toBackup() },
                standingOrders = dao.standingOrders().map { it.toBackup() },
                purchases = dao.purchases().map { it.toBackup(items[it.id].orEmpty()) },
            ) to dao.loans()
        }
        val withLoans = file.copy(
            loans = loans.map { loan ->
                val photo = loan.photoUri?.let { photos.read(it) }
                loan.toBackup(photo?.let(Base64.getEncoder()::encodeToString))
            },
        )
        val bytes = BackupCodec.encode(withLoans)
        if (bytes.size > BackupDocuments.MAX_BYTES) throw IOException("Sicherung zu groß: ${bytes.size} Bytes")
        documents.write(target, bytes)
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

    /**
     * Die Fotos landen vor der Transaktion im Speicher: Scheitert sie, räumt der nächste Start die Kopien weg. Ein
     * Foto, das sich nicht ablegen lässt, fehlt danach; die Leihe selbst bleibt.
     */
    private suspend fun replaceAll(file: BackupFile) {
        val loans = file.loans.map { loan ->
            val photo = loan.photo?.let { photos.store(Base64.getDecoder().decode(it)) }
            loan.toEntity(photo)
        }
        database.withTransaction {
            dao.deleteLoans()
            dao.deleteEntries()
            dao.deletePurchases()
            dao.deleteStandingOrders()
            dao.deletePersons()
            dao.insertPersons(file.persons.map { it.toEntity() })
            dao.insertStandingOrders(file.standingOrders.map { it.toEntity() })
            dao.insertPurchases(file.purchases.map { it.toEntity() })
            dao.insertPurchaseItems(
                file.purchases.flatMap { purchase ->
                    purchase.items.map { it.toEntity(purchase.id) }
                },
            )
            dao.insertEntries(file.entries.map { it.toEntity() })
            dao.insertLoans(loans)
        }
    }

    private companion object {
        const val TAG = "Backup"
    }
}
