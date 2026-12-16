package io.github.benjaminbiber.quitt.core.search

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchMatchTest {
    @Test
    fun `Name wird ohne Rücksicht auf Groß- und Kleinschreibung gefunden`() {
        assertTrue(matchesSearch("LENA", "Lena Maurer", null))
        assertTrue(matchesSearch("maurer", "Lena Maurer", null))
    }

    @Test
    fun `Akzente und Umlaute spielen keine Rolle`() {
        assertTrue(matchesSearch("zoe", "Zoë Brückner", null))
        assertTrue(matchesSearch("bruckner", "Zoë Brückner", null))
        assertTrue(matchesSearch("Brück", "Zoe Bruckner", null))
        assertTrue(matchesSearch("strasse", "Tom Straße", null))
    }

    @Test
    fun `Nummer wird über die Ziffern gefunden`() {
        assertTrue(matchesSearch("0151 234", "Jonas Seidl", "+49 151 2345678"))
        assertTrue(matchesSearch("2345", "Jonas Seidl", "0151-2345678"))
    }

    @Test
    fun `Ohne Treffer passt nichts`() {
        assertFalse(matchesSearch("Tom", "Lena Maurer", "0151 2345678"))
        assertFalse(matchesSearch("999", "Lena Maurer", "0151 2345678"))
        assertFalse(matchesSearch("123", "Lena Maurer", null))
    }

    @Test
    fun `Leere Suche passt immer`() {
        assertTrue(matchesSearch("  ", "Lena Maurer", null))
    }
}
