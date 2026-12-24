package io.github.benjaminbiber.quitt.feature.purchase

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.repo.PurchaseRepository
import java.time.Clock

/**
 * Abhängigkeiten der ViewModels unter `feature/purchase` direkt aus der Application, damit die Seiten auch in einer
 * Activity ohne `@AndroidEntryPoint` laufen, etwa in den Compose-Tests von `QuittApp`.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface PurchaseEntryPoint {
    fun purchaseRepository(): PurchaseRepository

    fun clock(): Clock
}
