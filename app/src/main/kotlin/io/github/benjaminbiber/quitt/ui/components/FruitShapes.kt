package io.github.benjaminbiber.quitt.ui.components

/**
 * Formen der Früchte als SVG-Pfade, Zeichenfläche 108 × 108, Standpunkt unten Mitte (54 / 77,5).
 * Quelle: docs/design.md › „Die Waage“.
 */
internal object FruitShapes {
    const val SIZE = 108f
    const val FOOT_X = 54f
    const val FOOT_Y = 77.5f

    const val QUINCE =
        "M54,37C58,34 64,34.5 67,39C69.5,42.75 73.5,46.5 75,52C76.3,56.8 74.5,68 69,73" +
            "C65.5,76.2 59,77.5 54,77.5C49,77.5 42.5,76.2 39,73C33.5,68 31.7,56.8 33,52" +
            "C34.5,46.5 38.5,42.75 41,39C44,34.5 50,34 54,37Z"
    const val PLUM = "M54,36C66,36 73,46 73,57C73,69 64,78 54,78C44,78 35,69 35,57C35,46 42,36 54,36Z"
    const val PLUM_FURROW = "M54,37C49,46 48.5,62 53,77.5"
    const val LEAF = "M55.5,36.5C57,28 65.5,23.5 74.5,25.5C72.5,33.5 64,38.5 55.5,36.5Z"
    const val STEM = "M52.6,38.5C52.4,34 51.4,30.6 49,27.6L52,25.6C54.8,29.2 55.8,33.4 55.8,38.5Z"

    /** Schale relativ zum Balkenende (0 / 0): Fäden enden bei y = 92, die Schale ist 108 breit und 21 tief. */
    const val PAN = "M-54,92h108c-4,15 -24,21 -54,21s-50,-6 -54,-21z"

    /** Die beiden Fäden einer Schale relativ zum Balkenende. */
    const val PAN_STRINGS = "M0,0L-46,92M0,0L46,92"
}
