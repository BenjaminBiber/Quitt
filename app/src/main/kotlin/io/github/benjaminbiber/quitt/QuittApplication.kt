package io.github.benjaminbiber.quitt

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import io.github.benjaminbiber.quitt.contacts.ContactSync
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class QuittApplication :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var contactSync: ContactSync

    /** Eigener Scope für Arbeit beim Start, die keinen Bildschirm braucht. */
    private val startScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        startScope.launch { contactSync.refresh() }
    }

    // Der Standard-Initializer ist im Manifest abgeschaltet, damit Worker per Hilt entstehen.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
}
