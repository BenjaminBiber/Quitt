package io.github.benjaminbiber.quitt.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/** Hält alle Widgets auf dem Startbildschirm aktuell. Ein Fehler dabei stört nie die eigentliche Arbeit. */
@Singleton
class WidgetUpdater internal constructor(
    private val states: Flow<WidgetState>,
    private val refresh: suspend () -> Unit,
) {
    @Inject
    constructor(@ApplicationContext context: Context, source: WidgetStateSource) :
        this(source.states, { QuittWidget().updateAll(context) })

    /** Beobachtet in [scope] den Stand; mehrere Änderungen kurz hintereinander ergeben eine Aktualisierung. */
    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope): Job = scope.launch {
        states
            .debounce(BUNDLE_MILLIS)
            .catch { Log.w(TAG, "Stand für das Widget nicht lesbar", it) }
            .collect { update() }
    }

    /** Aktualisiert sofort, für Arbeit im Hintergrund, nach der der Prozess enden kann. */
    suspend fun update() {
        try {
            refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Widget nicht aktualisiert", e)
        }
    }

    companion object {
        internal const val BUNDLE_MILLIS = 500L
        private const val TAG = "QuittWidget"
    }
}
