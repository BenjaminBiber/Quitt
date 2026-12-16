package io.github.benjaminbiber.quitt.demo

/**
 * Füllt eine leere App mit erfundenen Personen und Buchungen. Eine Implementierung gibt es nur im Debug-Build
 * unter `src/debug`; die Release-App kennt die Beispieldaten nicht.
 */
fun interface DemoDataLoader {
    /** Liefert den Text für die Meldung danach. */
    suspend fun load(): String
}
