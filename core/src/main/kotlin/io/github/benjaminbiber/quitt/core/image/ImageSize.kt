package io.github.benjaminbiber.quitt.core.image

/** Maße eines Bildes in Pixeln. */
public data class ImageSize(val width: Int, val height: Int) {
    init {
        require(width > 0 && height > 0) { "Bild ohne Fläche: ${width}x$height" }
    }
}
