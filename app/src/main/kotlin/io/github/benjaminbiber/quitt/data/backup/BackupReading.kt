package io.github.benjaminbiber.quitt.data.backup

/** Ergebnis des Lesens: eine vollständig geprüfte Sicherung oder der Grund, warum sie nicht taugt. */
sealed interface BackupReading {
    data class Valid(val file: BackupFile) : BackupReading

    data class Rejected(val problem: BackupProblem) : BackupReading
}
