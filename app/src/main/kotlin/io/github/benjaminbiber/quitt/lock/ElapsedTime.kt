package io.github.benjaminbiber.quitt.lock

/**
 * Zeit seit dem Gerätestart in Millisekunden. Anders als die `Clock` lässt sie sich nicht verstellen, sonst
 * ließe sich die Sperre durch Zurückdrehen der Uhr umgehen.
 */
fun interface ElapsedTime {
    fun millis(): Long
}
