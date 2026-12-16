package io.github.benjaminbiber.quitt.feature.settings

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import io.github.benjaminbiber.quitt.demo.DemoDataLoader
import io.github.benjaminbiber.quitt.lock.AppLockController
import io.github.benjaminbiber.quitt.lock.BiometricAuthenticator
import java.util.Optional

/** Abhängigkeiten der Seite direkt aus der Application, siehe `OverviewEntryPoint`. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface SettingsEntryPoint {
    fun settingsRepository(): SettingsRepository

    fun appLockController(): AppLockController

    fun authenticator(): BiometricAuthenticator

    /** Nur im Debug-Build vorhanden. */
    fun demoData(): Optional<DemoDataLoader>
}
