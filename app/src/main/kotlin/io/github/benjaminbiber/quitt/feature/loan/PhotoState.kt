package io.github.benjaminbiber.quitt.feature.loan

/** Was mit dem zuletzt gewählten Foto ist: [LOADING] wird verkleinert und abgelegt, [NO_APP] fand keine Kamera. */
enum class PhotoState { IDLE, LOADING, FAILED, NO_APP }
