package io.github.benjaminbiber.quitt

import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import org.robolectric.Shadows.shadowOf

/**
 * Merkt sich die ViewModels eines Tests. [finish] beendet ihre Arbeit und wartet darauf: Griffe sie noch auf die
 * schon geschlossene Datenbank zu, scheiterte daran irgendein späterer Test.
 */
internal class ViewModels {
    private val all = mutableListOf<ViewModel>()

    fun <T : ViewModel> keep(viewModel: T): T = viewModel.also { all += it }

    /** Vor dem Schließen der Datenbank aufrufen. */
    fun finish() = all.forEach { viewModel ->
        val job = viewModel.viewModelScope.coroutineContext.job
        viewModel.viewModelScope.cancel()
        val deadline = System.nanoTime() + WAIT_NANOS
        while (!job.isCompleted) {
            check(System.nanoTime() < deadline) { "${viewModel.javaClass.simpleName} arbeitet noch" }
            // Auf dem Haupt-Thread Wartendes muss laufen können, sonst endet die Arbeit nie.
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(1)
        }
    }

    private companion object {
        const val WAIT_NANOS = 10_000_000_000L
    }
}
