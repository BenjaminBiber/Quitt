package io.github.benjaminbiber.quitt.data.backup

/** Warum sich eine Datei nicht wiederherstellen lässt. */
enum class BackupProblem { UNREADABLE, TOO_LARGE, NOT_A_BACKUP, DAMAGED, NEWER_VERSION }
