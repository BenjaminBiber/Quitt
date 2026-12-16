package io.github.benjaminbiber.quitt.feature.insights

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import java.time.Clock

/** Abhängigkeiten des [InsightsViewModel] aus der Application, damit die Seite auch ohne Hilt-Activity läuft. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface InsightsEntryPoint {
    fun personRepository(): PersonRepository

    fun entryRepository(): EntryRepository

    fun clock(): Clock
}
