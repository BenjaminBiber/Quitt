package io.github.benjaminbiber.quitt.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AvatarColorsTest {
    private fun contrast(a: Color, b: Color): Float {
        val light = maxOf(a.luminance(), b.luminance())
        val dark = minOf(a.luminance(), b.luminance())
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun `acht verschiedene Farben`() {
        assertThat(AvatarPalette).hasSize(8)
        assertThat(AvatarPalette.toSet()).hasSize(8)
    }

    @Test
    fun `Initialen haben auf jeder Farbe mindestens 4,5 zu 1 Kontrast`() {
        AvatarPalette.forEach { background ->
            assertThat(contrast(background, avatarInk)).isAtLeast(4.5f)
        }
    }

    @Test
    fun `gleicher Name ergibt immer dieselbe Farbe`() {
        assertThat(avatarBackground("Lena Maurer")).isEqualTo(avatarBackground("Lena Maurer"))
        assertThat(avatarBackground(" Lena Maurer ")).isEqualTo(avatarBackground("Lena Maurer"))
    }

    @Test
    fun `verschiedene Namen verteilen sich auf mehrere Farben`() {
        val names =
            listOf(
                "Lena Maurer",
                "Jonas Seidl",
                "Tom Kern",
                "Anna Weber",
                "Mia Roth",
                "Paul Lang",
                "Eva Brand",
                "Ben Vogt",
            )
        assertThat(names.map(::avatarBackground).toSet().size).isAtLeast(4)
    }
}
