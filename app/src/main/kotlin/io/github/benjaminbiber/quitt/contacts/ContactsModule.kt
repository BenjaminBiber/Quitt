package io.github.benjaminbiber.quitt.contacts

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
object ContactsModule {
    @Provides
    @Singleton
    fun contactsSource(@ApplicationContext context: Context): ContactsSource =
        AndroidContactsSource(context, Dispatchers.IO)

    @Provides
    @Singleton
    fun contactPhotos(@ApplicationContext context: Context): ContactPhotos = FileContactPhotos(context, Dispatchers.IO)
}
