package io.github.benjaminbiber.quitt.feature.standing

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import io.github.benjaminbiber.quitt.standing.StandingOrderActionHandler
import io.github.benjaminbiber.quitt.standing.StandingOrderNotifier
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import java.time.Clock

/**
 * Abhängigkeiten der ViewModels unter `feature/standing` direkt aus der Application, damit die Seiten
 * auch in einer Activity ohne `@AndroidEntryPoint` laufen, etwa in den Compose-Tests von `QuittApp`.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface StandingEntryPoint {
    fun standingOrderRepository(): StandingOrderRepository

    fun personRepository(): PersonRepository

    fun standingOrderProcessor(): StandingOrderProcessor

    fun standingOrderActionHandler(): StandingOrderActionHandler

    fun standingOrderNotifier(): StandingOrderNotifier

    fun clock(): Clock
}
