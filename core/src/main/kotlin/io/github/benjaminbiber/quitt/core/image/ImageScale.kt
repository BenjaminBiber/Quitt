package io.github.benjaminbiber.quitt.core.image

/**
 * Verkleinert Fotos, bevor sie in der App landen: Ein Bild von der Kamera hat oft 12 Megapixel, für eine Leihe
 * reicht ein Bruchteil. Verkleinert wird nur, nie vergrößert, und immer mit gleichem Seitenverhältnis.
 */
public object ImageScale {
    /** Zielgröße, bei der die längere Seite höchstens [maxEdge] ist. */
    public fun fit(size: ImageSize, maxEdge: Int): ImageSize {
        require(maxEdge > 0) { "Kante muss positiv sein: $maxEdge" }
        val longer = maxOf(size.width, size.height)
        if (longer <= maxEdge) return size
        val factor = maxEdge.toDouble() / longer
        return ImageSize(
            width = (size.width * factor).toInt().coerceIn(1, maxEdge),
            height = (size.height * factor).toInt().coerceIn(1, maxEdge),
        )
    }

    /**
     * Größte Zweierpotenz, mit der sich das Bild beim Lesen schon verkleinern lässt, ohne dass die längere Seite
     * unter [maxEdge] fällt. Spart Speicher: Ein volles Kamerabild bräuchte rund 48 MB.
     */
    public fun sampleSize(size: ImageSize, maxEdge: Int): Int {
        require(maxEdge > 0) { "Kante muss positiv sein: $maxEdge" }
        val longer = maxOf(size.width, size.height)
        var sample = 1
        while (longer / (sample * 2) >= maxEdge) sample *= 2
        return sample
    }
}
