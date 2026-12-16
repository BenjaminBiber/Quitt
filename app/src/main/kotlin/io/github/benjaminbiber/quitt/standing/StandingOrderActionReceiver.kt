package io.github.benjaminbiber.quitt.standing

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.widget.WidgetUpdater
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Nimmt „Buchen“ und „Überspringen“ aus der Benachrichtigung entgegen; nur aus der eigenen App erreichbar. */
class StandingOrderActionReceiver : BroadcastReceiver() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun actionHandler(): StandingOrderActionHandler

        fun widgetUpdater(): WidgetUpdater
    }

    /** Was ein Intent aus [intent] beantwortet. */
    data class Answer(val id: StandingOrderId, val occurrence: LocalDate, val book: Boolean)

    override fun onReceive(context: Context, intent: Intent) {
        val answer = answerOf(intent) ?: return
        val dependencies = EntryPointAccessors.fromApplication(context, Dependencies::class.java)
        val result = goAsync()
        scope.launch {
            try {
                dependencies.actionHandler().answer(answer.id, answer.occurrence, answer.book)
                dependencies.widgetUpdater().update()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Antwort für Dauerauftrag ${answer.id.value} nicht verarbeitet", e)
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        const val ACTION_BOOK = "io.github.benjaminbiber.quitt.standing.BOOK"
        const val ACTION_SKIP = "io.github.benjaminbiber.quitt.standing.SKIP"
        const val EXTRA_ORDER_ID = "orderId"
        const val EXTRA_OCCURRENCE_EPOCH_DAY = "occurrenceEpochDay"
        private const val TAG = "StandingOrders"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Ausdrücklicher Intent auf diesen Receiver mit Auftrag und Termin. */
        fun intent(context: Context, id: StandingOrderId, occurrence: LocalDate, book: Boolean): Intent =
            Intent(context, StandingOrderActionReceiver::class.java)
                .setAction(if (book) ACTION_BOOK else ACTION_SKIP)
                .putExtra(EXTRA_ORDER_ID, id.value)
                .putExtra(EXTRA_OCCURRENCE_EPOCH_DAY, occurrence.toEpochDay())

        /** Liest Auftrag, Termin und Aktion; unvollständige oder fremde Intents ergeben null. */
        fun answerOf(intent: Intent): Answer? {
            val book = when (intent.action) {
                ACTION_BOOK -> true
                ACTION_SKIP -> false
                else -> return null
            }
            val id = intent.getLongExtra(EXTRA_ORDER_ID, 0L).takeIf { it > 0L } ?: return null
            if (!intent.hasExtra(EXTRA_OCCURRENCE_EPOCH_DAY)) return null
            val day = intent.getLongExtra(EXTRA_OCCURRENCE_EPOCH_DAY, 0L)
            return Answer(StandingOrderId(id), LocalDate.ofEpochDay(day), book)
        }
    }
}
