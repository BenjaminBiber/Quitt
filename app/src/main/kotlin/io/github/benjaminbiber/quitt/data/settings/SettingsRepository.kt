package io.github.benjaminbiber.quitt.data.settings

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<Settings>

    /** Liest, ändert und schreibt in einem Schritt. */
    suspend fun update(transform: (Settings) -> Settings)
}
