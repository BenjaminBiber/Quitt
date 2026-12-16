package io.github.benjaminbiber.quitt.demo

import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Macht `Optional<DemoDataLoader>` verfügbar; im Release bleibt es leer. */
@Module
@InstallIn(SingletonComponent::class)
interface OptionalDemoModule {
    @BindsOptionalOf
    fun loader(): DemoDataLoader
}
