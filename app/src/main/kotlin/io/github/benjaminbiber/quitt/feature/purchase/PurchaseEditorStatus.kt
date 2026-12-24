package io.github.benjaminbiber.quitt.feature.purchase

/**
 * Für Anschaffung und Position. [MISSING]: gibt es nicht mehr oder lässt sich nicht mehr ändern. [DELETED]: eben
 * gelöscht, nur bei einer Position.
 */
enum class PurchaseEditorStatus { LOADING, READY, MISSING, SAVING, SAVED, DELETED }
