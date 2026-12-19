package io.github.benjaminbiber.quitt.feature.overview

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.repo.LoanRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import java.time.Clock

/**
 * Abhängigkeiten des [OverviewViewModel] direkt aus der Application. So läuft die Seite auch in einer
 * Activity ohne `@AndroidEntryPoint`, etwa in den Compose-Tests von `QuittApp`.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface OverviewEntryPoint {
    fun personRepository(): PersonRepository

    fun loanRepository(): LoanRepository

    fun settingsRepository(): SettingsRepository

    fun clock(): Clock
}
