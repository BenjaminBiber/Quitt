package io.github.benjaminbiber.quitt.ui.theme

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AvatarColorsTest {
    @Test
    fun `acht verschiedene Farben`() {
        assertThat(AvatarPalette).hasSize(8)
        assertThat(AvatarPalette.toSet()).hasSize(8)
    }

    @Test
    fun `Initialen haben auf jeder Farbe mindestens 4,5 zu 1 Kontrast`() {
        AvatarPalette.forEach { background ->
            assertThat(contrast(avatarInk, background)).isAtLeast(4.5f)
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
        assertThat(names.map(::avatarBackground).toSet().size).isAtLeast(6)
    }

    @Test
    fun `die drei Personen der Bildvorlage sind auf einen Blick zu unterscheiden`() {
        val names = listOf("Lena Maurer", "Jonas Seidl", "Tom Kern")
        assertThat(names.map(::avatarBackground).toSet()).hasSize(3)
    }
}
