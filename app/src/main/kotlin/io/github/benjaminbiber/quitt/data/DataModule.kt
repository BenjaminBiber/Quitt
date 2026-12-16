package io.github.benjaminbiber.quitt.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.benjaminbiber.quitt.data.db.EntryDao
import io.github.benjaminbiber.quitt.data.db.PersonDao
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.db.StandingOrderDao
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomStandingOrderRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import io.github.benjaminbiber.quitt.data.settings.DataStoreSettingsRepository
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    private const val SETTINGS_FILE = "settings"

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): QuittDatabase =
        Room.databaseBuilder(context, QuittDatabase::class.java, QuittDatabase.FILE_NAME).build()

    @Provides
    fun personDao(database: QuittDatabase): PersonDao = database.personDao()

    @Provides
    fun entryDao(database: QuittDatabase): EntryDao = database.entryDao()

    @Provides
    fun standingOrderDao(database: QuittDatabase): StandingOrderDao = database.standingOrderDao()

    @Provides
    @Singleton
    fun personRepository(database: QuittDatabase, clock: Clock): PersonRepository =
        RoomPersonRepository(database, clock)

    @Provides
    @Singleton
    fun entryRepository(database: QuittDatabase, clock: Clock): EntryRepository = RoomEntryRepository(database, clock)

    @Provides
    @Singleton
    fun standingOrderRepository(database: QuittDatabase, clock: Clock): StandingOrderRepository =
        RoomStandingOrderRepository(database, clock)

    @Provides
    @Singleton
    fun settingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(SETTINGS_FILE) }

    @Provides
    @Singleton
    fun settingsRepository(dataStore: DataStore<Preferences>): SettingsRepository =
        DataStoreSettingsRepository(dataStore)
}
