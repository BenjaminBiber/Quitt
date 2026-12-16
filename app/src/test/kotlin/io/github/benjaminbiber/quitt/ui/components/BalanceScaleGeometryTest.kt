package io.github.benjaminbiber.quitt.ui.components

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import org.junit.Test

class BalanceScaleGeometryTest {
    private val geometry = BalanceScaleGeometry

    @Test
    fun `mehr bekommen neigt die Waage nach links`() {
        val tilt = geometry.tiltDegrees(Money.of(187, 70), Money.of(39, 50))
        val ends = geometry.beamEnds(tilt)

        // (187,70 − 39,50) / (187,70 + 39,50) × 14° ≈ 9,13°
        assertThat(tilt).isWithin(0.01f).of(9.13f)
        assertThat(ends.leftY).isGreaterThan(ends.rightY)
    }

    @Test
    fun `mehr schulden neigt die Waage nach rechts`() {
        val tilt = geometry.tiltDegrees(Money.of(10), Money.of(30))
        val ends = geometry.beamEnds(tilt)

        assertThat(tilt).isWithin(0.01f).of(-7f)
        assertThat(ends.rightY).isGreaterThan(ends.leftY)
    }

    @Test
    fun `gleiche Beträge halten die Waage waagrecht`() {
        val tilt = geometry.tiltDegrees(Money.of(42), Money.of(42))
        val ends = geometry.beamEnds(tilt)

        assertThat(tilt).isEqualTo(0f)
        assertThat(ends.leftY).isEqualTo(ends.rightY)
    }

    @Test
    fun `beide null halten die Waage waagrecht und die Schalen leer`() {
        assertThat(geometry.tiltDegrees(Money.ZERO, Money.ZERO)).isEqualTo(0f)
        assertThat(geometry.fruitScales(Money.ZERO, Money.ZERO)).isEqualTo(BalanceScaleGeometry.FruitScales(null, null))
    }

    @Test
    fun `nur eine Seite neigt bis zum Höchstwert`() {
        assertThat(geometry.tiltDegrees(Money.of(5), Money.ZERO)).isEqualTo(14f)
        assertThat(geometry.tiltDegrees(Money.ZERO, Money.of(5))).isEqualTo(-14f)
    }

    @Test
    fun `Balkenenden liegen auf dem Kreis um den Drehpunkt`() {
        val ends = geometry.beamEnds(0f)

        assertThat(ends.leftX).isEqualTo(176f - 112f)
        assertThat(ends.rightX).isEqualTo(176f + 112f)
        assertThat(ends.leftY).isEqualTo(34f)

        val tilted = geometry.beamEnds(14f)
        val dx = tilted.leftX - 176f
        val dy = tilted.leftY - 34f
        assertThat(dx * dx + dy * dy).isWithin(0.01f).of(112f * 112f)
    }

    @Test
    fun `die größere Seite bekommt die größte Frucht`() {
        val scales = geometry.fruitScales(Money.of(187, 70), Money.of(39, 50))

        assertThat(scales.incoming).isEqualTo(1.35f)
        // 0,7 + 0,65 × √(39,50 / 187,70) ≈ 0,998
        assertThat(scales.outgoing!!).isWithin(0.001f).of(0.998f)
    }

    @Test
    fun `gleiche Beträge ergeben gleich große Früchte`() {
        val scales = geometry.fruitScales(Money.of(20), Money.of(20))

        assertThat(scales.incoming).isEqualTo(1.35f)
        assertThat(scales.outgoing).isEqualTo(1.35f)
    }

    @Test
    fun `winzige Beträge bekommen die kleinste Frucht, null keine`() {
        val scales = geometry.fruitScales(Money(1), Money.of(10_000))
        assertThat(scales.incoming!!).isWithin(0.01f).of(0.7f)
        assertThat(scales.outgoing).isEqualTo(1.35f)

        val onlyOutgoing = geometry.fruitScales(Money.ZERO, Money.of(3))
        assertThat(onlyOutgoing.incoming).isNull()
        assertThat(onlyOutgoing.outgoing).isEqualTo(1.35f)
    }

    @Test
    fun `negative Eingaben zählen mit ihrem Betrag`() {
        assertThat(geometry.tiltDegrees(Money.of(-10), Money.of(10))).isEqualTo(0f)
    }

    @Test
    fun `alles passt bei voller Neigung und größter Frucht in die Zeichenfläche`() {
        val ends = geometry.beamEnds(14f)
        val lowestPan = maxOf(ends.leftY, ends.rightY) + BalanceScaleGeometry.PAN_BOTTOM
        val highestFruit = minOf(ends.leftY, ends.rightY) + BalanceScaleGeometry.FRUIT_FOOT -
            (FruitShapes.FOOT_Y - FRUIT_TOP) * BalanceScaleGeometry.MAX_FRUIT

        assertThat(lowestPan).isAtMost(BalanceScaleGeometry.HEIGHT)
        assertThat(highestFruit).isAtLeast(0f)
    }

    private companion object {
        /** Oberkante des Blatts in den Fruchtformen. */
        const val FRUIT_TOP = 23.5f
    }
}
