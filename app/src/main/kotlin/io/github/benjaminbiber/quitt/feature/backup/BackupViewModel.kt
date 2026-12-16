package io.github.benjaminbiber.quitt.feature.backup

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.data.backup.BackupFile
import io.github.benjaminbiber.quitt.data.backup.BackupReading
import io.github.benjaminbiber.quitt.data.backup.BackupService
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Sichern, Wiederherstellen und CSV-Export. Es läuft immer nur eins davon. */
class BackupViewModel(private val service: BackupService, private val clock: Clock) : ViewModel() {
    private val mutableState = MutableStateFlow(BackupState())
    val state: StateFlow<BackupState> = mutableState.asStateFlow()

    /** Geprüfte Datei, die auf „Ersetzen“ wartet. */
    private var candidate: BackupFile? = null

    /** Vorschlag für den Dateinamen, etwa `quitt-2026-12-16.json`. */
    fun fileName(extension: String): String = "quitt-${LocalDate.now(clock)}.$extension"

    fun save(target: Uri) = work(failure = BackupMessage.WRITE_FAILED) {
        service.export(target)
        BackupState(message = BackupMessage.SAVED)
    }

    fun saveCsv(target: Uri) = work(failure = BackupMessage.WRITE_FAILED) {
        service.exportCsv(target)
        BackupState(message = BackupMessage.CSV_SAVED)
    }

    /** Liest die Datei und zeigt die Vorschau; geändert wird erst mit [confirmRestore]. */
    fun open(source: Uri) = work(failure = BackupMessage.UNREADABLE) {
        when (val reading = service.read(source)) {
            is BackupReading.Rejected -> BackupState(message = BackupMessage.of(reading.problem))
            is BackupReading.Valid -> {
                candidate = reading.file
                BackupState(preview = previewOf(reading.file))
            }
        }
    }

    fun confirmRestore() {
        val file = candidate ?: return
        work(failure = BackupMessage.RESTORE_FAILED) {
            service.restore(file)
            BackupState(message = BackupMessage.RESTORED)
        }
    }

    fun cancelRestore() {
        candidate = null
        mutableState.update { it.copy(preview = null) }
    }

    fun noFileApp() = mutableState.update { it.copy(message = BackupMessage.NO_FILE_APP) }

    fun messageShown() = mutableState.update { it.copy(message = null) }

    private fun work(failure: BackupMessage, block: suspend () -> BackupState) {
        if (mutableState.value.busy) return
        candidate = null
        mutableState.value = BackupState(busy = true)
        viewModelScope.launch {
            mutableState.value = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Sicherung: $failure", e)
                BackupState(message = failure)
            }
        }
    }

    private fun previewOf(file: BackupFile): BackupPreview {
        val date = file.createdAt.atZone(clock.zone).toLocalDate()
        val pattern = if (date.year == LocalDate.now(clock).year) "d. MMMM" else "d. MMMM yyyy"
        return BackupPreview(
            persons = file.persons.size,
            entries = file.entries.size,
            date = date.format(DateTimeFormatter.ofPattern(pattern, Locale.GERMANY)),
        )
    }

    private companion object {
        const val TAG = "Backup"
    }
}
