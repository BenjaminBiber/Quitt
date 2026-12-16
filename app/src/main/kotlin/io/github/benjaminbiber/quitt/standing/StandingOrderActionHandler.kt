package io.github.benjaminbiber.quitt.standing

import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import java.time.LocalDate
import javax.inject.Inject

/** Antwort aus der Benachrichtigung: wirkt genau auf diesen einen Termin. */
class StandingOrderActionHandler @Inject constructor(
    private val orders: StandingOrderRepository,
    private val processor: StandingOrderProcessor,
    private val notifier: StandingOrderNotifier,
) {
    suspend fun answer(id: StandingOrderId, occurrence: LocalDate, book: Boolean) {
        // Ein zweites Antippen oder ein schon beantworteter Termin ändert nichts: Die Wassermarke geht nie zurück.
        if (book) orders.book(id, occurrence) else orders.skip(id, occurrence)
        notifier.cancel(id)
        // Warten weitere Termine, kommt für den nächsten gleich eine neue Benachrichtigung.
        notifier.show(processor.run())
    }
}
