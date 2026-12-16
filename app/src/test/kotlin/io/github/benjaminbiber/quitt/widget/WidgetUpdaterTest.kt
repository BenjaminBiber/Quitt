package io.github.benjaminbiber.quitt.widget

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class WidgetUpdaterTest {
    private fun state(cents: Long) = WidgetState.Content(Money(cents), emptyList())

    @Test
    fun `mehrere Änderungen kurz hintereinander ergeben eine Aktualisierung`() = runTest {
        val states = MutableStateFlow<WidgetState>(state(0))
        var updates = 0
        WidgetUpdater(states) { updates++ }.start(backgroundScope)
        advanceTimeBy(WidgetUpdater.BUNDLE_MILLIS + 1)
        assertThat(updates).isEqualTo(1)

        repeat(5) {
            states.value = state(it + 1L)
            advanceTimeBy(100)
        }
        assertThat(updates).isEqualTo(1)
        advanceTimeBy(WidgetUpdater.BUNDLE_MILLIS)

        assertThat(updates).isEqualTo(2)
    }

    @Test
    fun `Fehler beim Lesen oder Aktualisieren bleiben folgenlos`() = runTest {
        WidgetUpdater(emptyFlow()) { error("kaputt") }.update()
        val job = WidgetUpdater(flow { error("kaputt") }) {}.start(backgroundScope)
        runCurrent()

        assertThat(job.isCompleted).isTrue()
        assertThat(job.isCancelled).isFalse()
    }
}
