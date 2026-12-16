package io.github.benjaminbiber.quitt.ui.components

import io.github.benjaminbiber.quitt.core.money.Money
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Rechenteil der Waage ohne Compose. Alle Maße in Einheiten der Zeichenfläche 352 × 212;
 * beim Zeichnen wird mit `Breite / 352` skaliert. Regeln: docs/design.md › „Die Waage“.
 */
internal object BalanceScaleGeometry {
    const val WIDTH = 352f
    const val HEIGHT = 212f
    const val PIVOT_X = WIDTH / 2
    const val PIVOT_Y = 34f
    const val ARM = 112f
    const val MAX_TILT = 14f
    const val MIN_FRUIT = 0.7f
    const val MAX_FRUIT = 1.35f

    /** Standpunkt der Frucht unter dem Balkenende. */
    const val FRUIT_FOOT = 93f

    /** Unterkante der Schale unter dem Balkenende. */
    const val PAN_BOTTOM = 113f
    const val BEAM_WIDTH = 7f
    const val STRING_WIDTH = 1.6f
    const val STRING_ALPHA = 0.45f
    const val PIVOT_RADIUS = 11f
    const val PIVOT_HOLE_RADIUS = 4f
    const val FURROW_WIDTH = 2.4f
    const val FURROW_ALPHA = 0.28f

    /**
     * Neigung in Grad aus `(bekommst − schuldest) / (bekommst + schuldest)`, höchstens 14°.
     * Positiv = links (Quitte) unten. Beide null: waagrecht.
     */
    fun tiltDegrees(incoming: Money, outgoing: Money): Float {
        val inCents = abs(incoming.cents)
        val outCents = abs(outgoing.cents)
        val total = inCents + outCents
        if (total == 0L) return 0f
        // Ein Verhältnis zweier Cent-Beträge, kein Geldbetrag: hier ist Fließkomma richtig.
        val ratio = (inCents - outCents).toDouble() / total.toDouble()
        return (ratio * MAX_TILT).toFloat()
    }

    /** Balkenenden bei [tiltDegrees]; y wächst nach unten. */
    fun beamEnds(tiltDegrees: Float): BeamEnds {
        val radians = Math.toRadians(tiltDegrees.toDouble())
        val dx = (ARM * cos(radians)).toFloat()
        val dy = (ARM * sin(radians)).toFloat()
        return BeamEnds(
            leftX = PIVOT_X - dx,
            leftY = PIVOT_Y + dy,
            rightX = PIVOT_X + dx,
            rightY = PIVOT_Y - dy,
        )
    }

    /**
     * Fruchtgröße nach Wurzel des Betrags, bezogen auf die größere Seite: die größere bekommt 1,35,
     * die kleinere `0,7 + 0,65 × √(klein / groß)`. Bei 0 € liegt keine Frucht auf der Schale (null).
     */
    fun fruitScales(incoming: Money, outgoing: Money): FruitScales {
        val inCents = abs(incoming.cents)
        val outCents = abs(outgoing.cents)
        val larger = maxOf(inCents, outCents)
        fun scale(cents: Long): Float? = when (cents) {
            0L -> null
            larger -> MAX_FRUIT
            else -> {
                val root = sqrt(cents.toDouble() / larger.toDouble()).toFloat()
                MIN_FRUIT + (MAX_FRUIT - MIN_FRUIT) * root
            }
        }
        return FruitScales(incoming = scale(inCents), outgoing = scale(outCents))
    }

    data class BeamEnds(val leftX: Float, val leftY: Float, val rightX: Float, val rightY: Float)

    /** Größe der Quitte (links) und der Pflaume (rechts); null = keine Frucht. */
    data class FruitScales(val incoming: Float?, val outgoing: Float?)
}
