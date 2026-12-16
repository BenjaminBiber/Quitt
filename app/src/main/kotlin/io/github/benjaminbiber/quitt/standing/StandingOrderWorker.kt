package io.github.benjaminbiber.quitt.standing

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Täglicher Lauf im Hintergrund: bucht fällige Termine und fragt bei den übrigen nach. */
@HiltWorker
class StandingOrderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val processor: StandingOrderProcessor,
    private val notifier: StandingOrderNotifier,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        notifier.show(processor.run())
        return Result.success()
    }
}
