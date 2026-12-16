package io.github.benjaminbiber.quitt.time

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

/** Die einzige Quelle für „jetzt“. Tests ersetzen sie durch eine feste Uhr. */
@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    @Provides
    fun clock(): Clock = Clock.systemDefaultZone()
}
