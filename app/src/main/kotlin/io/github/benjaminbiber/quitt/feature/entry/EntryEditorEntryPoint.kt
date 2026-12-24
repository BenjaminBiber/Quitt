package io.github.benjaminbiber.quitt.feature.entry

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.PurchaseRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import java.time.Clock

/**
 * Abhängigkeiten des [EntryEditorViewModel] direkt aus der Application, damit die Seite auch in einer
 * Activity ohne `@AndroidEntryPoint` läuft, etwa in den Compose-Tests von `QuittApp`.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface EntryEditorEntryPoint {
    fun personRepository(): PersonRepository

    fun entryRepository(): EntryRepository

    fun purchaseRepository(): PurchaseRepository

    fun standingOrderRepository(): StandingOrderRepository

    fun standingOrderProcessor(): StandingOrderProcessor

    fun clock(): Clock
}
