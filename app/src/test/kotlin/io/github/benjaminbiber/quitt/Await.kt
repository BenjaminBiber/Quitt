package io.github.benjaminbiber.quitt

import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.robolectric.Shadows.shadowOf

private const val WAIT_MILLIS = 30_000L

/**
 * Wartet auf etwas, das über Datenbank und ViewModel kommt. `waitUntil` allein reicht dafür nicht:
 * Antworten laufen über die Hauptschleife, und Änderungen am Compose-Zustand von außerhalb der Oberfläche verteilt
 * im Gesamtlauf der Tests niemand, weil der Verteiler noch an der Hauptschleife des allerersten Tests hängt.
 */
fun ComposeTestRule.await(what: String = "Bedingung", condition: () -> Boolean) = waitUntil(what, WAIT_MILLIS) {
    shadowOf(Looper.getMainLooper()).idle()
    Snapshot.sendApplyNotifications()
    condition()
}

/**
 * Wartet in Tests ohne Oberfläche auf einen Zustand. Das ViewModel läuft dabei wie in der App auf der Hauptschleife;
 * mit `UnconfinedTestDispatcher` schrieben mehrere Datenbank-Threads gleichzeitig in seinen Zustand.
 */
suspend fun <V : ViewModel, S> V.await(state: V.() -> S, check: (S) -> Boolean): S = withTimeout(WAIT_MILLIS) {
    while (!check(state())) {
        shadowOf(Looper.getMainLooper()).idle()
        delay(5)
    }
    state()
}
