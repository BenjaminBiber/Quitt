package io.github.benjaminbiber.quitt.feature.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.repo.PurchaseRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Eine Anschaffung mit ihren Positionen (FR-75). */
class PurchaseDetailViewModel(
    private val purchases: PurchaseRepository,
    private val clock: Clock,
    private val purchaseId: PurchaseId,
) : ViewModel() {
    val state: StateFlow<PurchaseDetailState> = purchases.observeAll()
        .map { all ->
            all.find { it.id == purchaseId }
                ?.let { PurchaseDetailState.Content(it, LocalDate.now(clock)) }
                ?: PurchaseDetailState.Gone
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PurchaseDetailState.Loading)

    /** Ohne Rückgängig; Buchungen aus dem Aufteilen bleiben. Danach ist der Zustand `Gone`. */
    fun delete() {
        viewModelScope.launch { purchases.delete(purchaseId) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
