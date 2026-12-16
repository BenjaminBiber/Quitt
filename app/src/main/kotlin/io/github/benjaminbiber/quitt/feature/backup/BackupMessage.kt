package io.github.benjaminbiber.quitt.feature.backup

import androidx.annotation.StringRes
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.backup.BackupProblem

/** Rückmeldung der Seite „Sicherung“. Fehler bleiben stehen, bis man sie wegtippt. */
enum class BackupMessage(@StringRes val text: Int, val isError: Boolean = true) {
    SAVED(R.string.backup_saved, isError = false),
    CSV_SAVED(R.string.backup_csv_saved, isError = false),
    RESTORED(R.string.backup_restored, isError = false),
    WRITE_FAILED(R.string.backup_write_failed),
    RESTORE_FAILED(R.string.backup_restore_failed),
    NO_FILE_APP(R.string.backup_no_file_app),
    UNREADABLE(R.string.backup_unreadable),
    TOO_LARGE(R.string.backup_too_large),
    NOT_A_BACKUP(R.string.backup_not_a_backup),
    DAMAGED(R.string.backup_damaged),
    NEWER_VERSION(R.string.backup_newer_version),
    ;

    companion object {
        fun of(problem: BackupProblem): BackupMessage = when (problem) {
            BackupProblem.UNREADABLE -> UNREADABLE
            BackupProblem.TOO_LARGE -> TOO_LARGE
            BackupProblem.NOT_A_BACKUP -> NOT_A_BACKUP
            BackupProblem.DAMAGED -> DAMAGED
            BackupProblem.NEWER_VERSION -> NEWER_VERSION
        }
    }
}
