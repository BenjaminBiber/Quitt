package io.github.benjaminbiber.quitt.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Maße für eine Widget-Größe. Ein Widget kann nicht scrollen, deshalb richten sich Schrift und Zahl der
 * Personen nach dem Platz, auch bei großer Schrift im System.
 */
internal class WidgetMetrics(size: DpSize, private val fontScale: Float) {
    val wide = size.width >= WIDE_FROM
    val low = size.height < LOW_BELOW

    /** Auf großen Widgets wächst die Schrift mit. */
    private val zoom = if (size.width >= ROOMY_FROM.width && size.height >= ROOMY_FROM.height) ROOMY_ZOOM else 1f

    /** Betrag und Richtung stehen bei großer Schrift untereinander. */
    val stacked = fontScale >= STACKED_FONT_SCALE

    /** Breite der Spalte mit dem Gesamtsaldo. */
    val totalWidth: Dp = if (wide) (size.width - PADDING * 2 - GAP) * TOTAL_SHARE else size.width - PADDING * 2

    private val peopleWidth: Dp = size.width - PADDING * 2 - GAP - totalWidth

    /** Die lange Überschrift braucht zwei Zeilen; niedrig oder bei großer Schrift reicht nur die kurze. */
    val shortHeadline = low || stacked

    /** Niedrig etwas weniger Rand, damit das Plus seine volle Berührungsfläche behält. */
    val verticalPadding: Dp = if (low) 8.dp else PADDING

    private val labelHeight: Dp = (12.dp * fontScale).coerceAtMost(if (low) 13.dp else 18.dp) * zoom
    private val nameHeight: Dp = (14.dp * fontScale).coerceAtMost(if (low) 18.dp else 22.dp) * zoom
    val labelSize: TextUnit = sp(labelHeight)

    private val rowHeight: Dp = (nameHeight + labelHeight * (if (stacked) 2 else 1)) * LINE_HEIGHT

    /** So viele Personen passen ganz hinein, mindestens eine. */
    val people: Int = ((size.height - verticalPadding * 2 + ROW_GAP) / (rowHeight + ROW_GAP)).toInt()
        .coerceIn(1, WidgetState.MAX_PEOPLE)

    /** Größte Schrift, mit der [amount] in eine Zeile passt. */
    fun amountSize(amount: String): TextUnit =
        sp((if (low) MAX_AMOUNT_LOW else MAX_AMOUNT * fontScale * zoom).coerceAtMost(totalWidth / widthFactor(amount)))

    /** Auf großen Widgets bleibt ein langer Name in normaler Größe, damit er möglichst ganz dasteht. */
    fun nameSize(name: String): TextUnit {
        val fits = nameHeight * (name.length * NAME_GLYPH) <= peopleWidth
        return sp(if (fits) nameHeight else nameHeight / zoom)
    }

    /** Schrift für Betrag und Richtung einer Person, damit auch bei hohen Beträgen das Wort ganz dasteht. */
    fun balanceSize(amount: String): TextUnit {
        val factor = widthFactor(amount) + if (stacked) 0f else DIRECTION_WIDTH
        return sp(labelHeight.coerceAtMost(peopleWidth / factor))
    }

    private fun widthFactor(amount: String): Float =
        amount.sumOf { if (it.isDigit() || it == '€') WIDE_GLYPH else NARROW_GLYPH }.toFloat()

    /** Gewünschte Größe auf dem Bildschirm, Systemschriftgröße herausgerechnet. */
    private fun sp(onScreen: Dp): TextUnit = (onScreen.value / fontScale).sp

    companion object {
        val PADDING = 12.dp
        val GAP = 12.dp
        val BUTTON = 48.dp
        val ROW_GAP = 8.dp
        private val WIDE_FROM = 250.dp
        private val LOW_BELOW = 150.dp
        private val ROOMY_FROM = QuittWidget.ROOMY
        private const val ROOMY_ZOOM = 1.15f
        private val MAX_AMOUNT = 28.dp
        private val MAX_AMOUNT_LOW = 20.dp
        private const val TOTAL_SHARE = 0.42f
        private const val LINE_HEIGHT = 1.4f
        private const val STACKED_FONT_SCALE = 1.3f

        // Breite fetter Zeichen der Systemschrift im Verhältnis zur Schriftgröße, mit etwas Luft.
        private const val WIDE_GLYPH = 0.6
        private const val NARROW_GLYPH = 0.3

        // Durchschnitt über einen Namen
        private const val NAME_GLYPH = 0.5f

        // „ schuldest du“ samt Abstand
        private const val DIRECTION_WIDTH = 6.4f
    }
}
