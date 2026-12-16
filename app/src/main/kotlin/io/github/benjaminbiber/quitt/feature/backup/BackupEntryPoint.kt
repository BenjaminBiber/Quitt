package io.github.benjaminbiber.quitt.feature.backup

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.backup.BackupService
import java.time.Clock

/** Abhängigkeiten der Seite direkt aus der Application, siehe `OverviewEntryPoint`. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface BackupEntryPoint {
    fun backupService(): BackupService

    fun clock(): Clock
}
