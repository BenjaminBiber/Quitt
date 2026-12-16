package io.github.benjaminbiber.quitt.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.benjaminbiber.quitt.data.db.QuittDatabase

/** Frische In-Memory-Datenbank für Robolectric-Tests; nach dem Test mit `close()` schließen. */
fun inMemoryDatabase(): QuittDatabase = Room
    .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), QuittDatabase::class.java)
    .build()
