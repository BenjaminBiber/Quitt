package io.github.benjaminbiber.quitt.standing

import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Clock
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Plant den täglichen Lauf und holt beim App-Start sofort nach (FR-32). */
class StandingOrderScheduler @Inject constructor(
    private val clock: Clock,
    private val processor: StandingOrderProcessor,
    private val notifier: StandingOrderNotifier,
) {
    /** Einmal am Tag gegen 8 Uhr; ein schon geplanter Lauf bleibt, wie er ist. Keine exakten Alarme. */
    fun schedule(workManager: WorkManager) {
        val request = PeriodicWorkRequestBuilder<StandingOrderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntilMorning().toMillis(), TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Beim App-Start: planen und in [scope] (nie auf dem Haupt-Thread) einmal nachholen. */
    fun onAppStart(workManager: WorkManager, scope: CoroutineScope): Job {
        schedule(workManager)
        return scope.launch {
            try {
                notifier.show(processor.run())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Daueraufträge beim Start nicht nachgeholt", e)
            }
        }
    }

    internal fun delayUntilMorning(): Duration {
        val now = ZonedDateTime.now(clock)
        val today = now.toLocalDate().atTime(MORNING).atZone(clock.zone)
        val next = if (now.isBefore(today)) today else now.toLocalDate().plusDays(1).atTime(MORNING).atZone(clock.zone)
        return Duration.between(now, next)
    }

    companion object {
        const val WORK_NAME = "standing_orders_daily"
        private const val TAG = "StandingOrders"
        private val MORNING: LocalTime = LocalTime.of(8, 0)
    }
}
