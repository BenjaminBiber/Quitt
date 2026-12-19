package io.github.benjaminbiber.quitt

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import dagger.hilt.android.HiltAndroidApp
import io.github.benjaminbiber.quitt.contacts.ContactSync
import io.github.benjaminbiber.quitt.loan.LoanPhotoCleanup
import io.github.benjaminbiber.quitt.standing.StandingOrderScheduler
import io.github.benjaminbiber.quitt.widget.WidgetUpdater
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@HiltAndroidApp
class QuittApplication :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var contactSync: ContactSync

    @Inject lateinit var standingOrderScheduler: StandingOrderScheduler

    @Inject lateinit var widgetUpdater: WidgetUpdater

    @Inject lateinit var loanPhotoCleanup: LoanPhotoCleanup

    /** Lebt so lange wie der Prozess; Arbeit beim Start läuft hier, nie auf dem Haupt-Thread. */
    private val startScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Der Standard-Initializer ist im Manifest abgeschaltet, damit Worker per Hilt entstehen.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        standingOrderScheduler.onAppStart(WorkManager.getInstance(this), startScope)
        widgetUpdater.start(startScope)
        contactSync.onAppStart(startScope)
        loanPhotoCleanup.onAppStart(startScope)
    }
}
