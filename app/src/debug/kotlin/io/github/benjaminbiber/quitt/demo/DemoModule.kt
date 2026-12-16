package io.github.benjaminbiber.quitt.demo

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface DemoModule {
    @Binds
    fun loader(data: DemoData): DemoDataLoader
}
