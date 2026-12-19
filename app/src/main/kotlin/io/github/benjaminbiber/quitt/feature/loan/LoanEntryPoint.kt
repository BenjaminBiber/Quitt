package io.github.benjaminbiber.quitt.feature.loan

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.repo.LoanRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.loan.LoanPhotos
import java.time.Clock

/**
 * Abhängigkeiten des [LoanEditorViewModel] direkt aus der Application, damit die Seite auch in einer Activity ohne
 * `@AndroidEntryPoint` läuft, etwa in den Compose-Tests von `QuittApp`.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface LoanEntryPoint {
    fun personRepository(): PersonRepository

    fun loanRepository(): LoanRepository

    fun loanPhotos(): LoanPhotos

    fun clock(): Clock
}
