package io.github.benjaminbiber.quitt.feature.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.core.money.sum
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.repo.PurchaseRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Liste der Anschaffungen, offene getrennt von den aufgeteilten (FR-70, FR-72). */
class PurchasesViewModel(purchases: PurchaseRepository, private val clock: Clock) : ViewModel() {
    val state: StateFlow<PurchasesState> = purchases.observeAll()
        .map { buildState(it, LocalDate.now(clock)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PurchasesState.Loading)

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        internal fun buildState(purchases: List<Purchase>, today: LocalDate): PurchasesState {
            if (purchases.isEmpty()) return PurchasesState.Empty
            val (distributed, open) = purchases.partition { it.isDistributed }
            return PurchasesState.Content(open.map { it.amount }.sum(), open, distributed, today)
        }
    }
}
