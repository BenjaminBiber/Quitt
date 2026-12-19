package io.github.benjaminbiber.quitt.core.image

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class ImageScaleTest {
    @Test
    fun `große Fotos schrumpfen auf die längste Kante, im selben Verhältnis`() {
        assertThat(ImageScale.fit(ImageSize(4000, 3000), 1280)).isEqualTo(ImageSize(1280, 960))
        assertThat(ImageScale.fit(ImageSize(3000, 4000), 1280)).isEqualTo(ImageSize(960, 1280))
        assertThat(ImageScale.fit(ImageSize(4032, 1960), 1280)).isEqualTo(ImageSize(1280, 622))
    }

    @Test
    fun `kleine Bilder bleiben, wie sie sind`() {
        assertThat(ImageScale.fit(ImageSize(800, 600), 1280)).isEqualTo(ImageSize(800, 600))
        assertThat(ImageScale.fit(ImageSize(1280, 1280), 1280)).isEqualTo(ImageSize(1280, 1280))
    }

    @Test
    fun `sehr schmale Bilder behalten mindestens einen Pixel`() {
        assertThat(ImageScale.fit(ImageSize(10_000, 2), 1280)).isEqualTo(ImageSize(1280, 1))
    }

    @Test
    fun `beim Lesen wird nur so weit verkleinert, dass die Kante noch reicht`() {
        assertThat(ImageScale.sampleSize(ImageSize(4000, 3000), 1280)).isEqualTo(2)
        assertThat(ImageScale.sampleSize(ImageSize(6000, 4000), 1280)).isEqualTo(4)
        assertThat(ImageScale.sampleSize(ImageSize(5120, 100), 1280)).isEqualTo(4)
        assertThat(ImageScale.sampleSize(ImageSize(2559, 100), 1280)).isEqualTo(1)
        assertThat(ImageScale.sampleSize(ImageSize(640, 480), 1280)).isEqualTo(1)
    }

    @Test
    fun `Bilder ohne Fläche gibt es nicht`() {
        assertThrows(IllegalArgumentException::class.java) { ImageSize(0, 10) }
        assertThrows(IllegalArgumentException::class.java) { ImageScale.fit(ImageSize(10, 10), 0) }
    }
}
