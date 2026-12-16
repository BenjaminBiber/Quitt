package io.github.benjaminbiber.quitt.data

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import javax.inject.Singleton

/** Getrennt von [DataModule], damit Tests nur die Datei gegen eine Datenbank im Speicher tauschen. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): QuittDatabase =
        Room.databaseBuilder(context, QuittDatabase::class.java, QuittDatabase.FILE_NAME).build()
}
