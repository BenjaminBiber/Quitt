package io.github.benjaminbiber.quitt.standing

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.widget.WidgetUpdater
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class StandingOrderWorkerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var db: QuittDatabase
    private lateinit var data: StandingOrderTestData
    private lateinit var notifier: StandingOrderNotifier
    private var tom = PersonId(0)
    private var widgetUpdates = 0

    @Before
    fun setUp() = runTest {
        db = inMemoryDatabase()
        data = StandingOrderTestData(db, Fixtures.clock)
        notifier = StandingOrderNotifier(app)
        tom = data.tom()
    }

    @After
    fun tearDown() = db.close()

    private fun shownCount() = app.getSystemService(NotificationManager::class.java).activeNotifications
        .count { it.tag == StandingOrderNotifier.TAG }

    private fun worker(): StandingOrderWorker = TestListenableWorkerBuilder<StandingOrderWorker>(app)
        .setWorkerFactory(
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker = StandingOrderWorker(
                    appContext,
                    workerParameters,
                    data.processor,
                    notifier,
                    WidgetUpdater(emptyFlow()) { widgetUpdates++ },
                )
            },
        )
        .build()

    private fun workManager(): WorkManager {
        val config = Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, config)
        return WorkManager.getInstance(app)
    }

    private fun scheduler(clock: Clock = Fixtures.clock) = StandingOrderScheduler(clock, data.processor, notifier)

    @Test
    fun `der Worker bucht automatische Termine und fragt bei den anderen nach`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        data.addFuel(tom, LocalDate.of(2026, 10, 15))
        data.addFuel(tom, LocalDate.of(2026, 10, 15), mode = BookingMode.ASK, title = "Garage")

        val result = worker().doWork()

        assertThat(result).isEqualTo(ListenableWorker.Result.success())
        assertThat(data.entries.observeForPerson(tom).first()).hasSize(3)
        assertThat(shownCount()).isEqualTo(1)
        assertThat(widgetUpdates).isEqualTo(1)
    }

    @Test
    fun `der Worker läuft auch ohne Benachrichtigungs-Berechtigung durch`() = runTest {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        data.addFuel(tom, LocalDate.of(2026, 10, 15), mode = BookingMode.ASK)

        val result = worker().doWork()

        assertThat(result).isEqualTo(ListenableWorker.Result.success())
        assertThat(shownCount()).isEqualTo(0)
    }

    @Test
    fun `der tägliche Lauf wird einmal geplant, gegen 8 Uhr`() {
        val workManager = workManager()

        scheduler().schedule(workManager)
        val first = workManager.getWorkInfosForUniqueWork(StandingOrderScheduler.WORK_NAME).get().single()
        scheduler().schedule(workManager)
        val again = workManager.getWorkInfosForUniqueWork(StandingOrderScheduler.WORK_NAME).get().single()

        assertThat(again.id).isEqualTo(first.id)
        assertThat(first.state).isEqualTo(WorkInfo.State.ENQUEUED)
        assertThat(first.periodicityInfo?.repeatIntervalMillis).isEqualTo(TimeUnit.DAYS.toMillis(1))
        // Heute ist 10 Uhr: Der erste Lauf kommt morgen um 8.
        assertThat(first.initialDelayMillis).isEqualTo(Duration.ofHours(22).toMillis())
    }

    @Test
    fun `vor 8 Uhr kommt der erste Lauf noch am selben Morgen`() {
        val clock = MutableClock(LocalDateTime.of(2026, 12, 16, 6, 30))

        assertThat(scheduler(clock).delayUntilMorning()).isEqualTo(Duration.ofMinutes(90))
    }

    @Test
    fun `in der Nacht der Zeitumstellung zählt die Uhrzeit, nicht die Stundenzahl`() {
        // 28.3.2027: Die Uhr springt um 2 Uhr auf 3 Uhr. Von 0 bis 8 Uhr sind es nur 7 Stunden.
        val clock = MutableClock(LocalDateTime.of(2027, 3, 28, 0, 0))

        assertThat(scheduler(clock).delayUntilMorning()).isEqualTo(Duration.ofHours(7))
    }

    @Test
    fun `beim App-Start wird geplant und sofort nachgebucht`() = runTest {
        val workManager = workManager()
        data.addFuel(tom, LocalDate.of(2026, 10, 15))

        scheduler().onAppStart(workManager, this).join()

        assertThat(data.entries.observeForPerson(tom).first().map { it.date }.sorted()).containsExactly(
            LocalDate.of(2026, 10, 15),
            LocalDate.of(2026, 11, 15),
            LocalDate.of(2026, 12, 15),
        ).inOrder()
        assertThat(workManager.getWorkInfosForUniqueWork(StandingOrderScheduler.WORK_NAME).get()).hasSize(1)
    }

    @Test
    fun `ein Fehler beim Start bringt die App nicht zum Absturz`() = runTest {
        val workManager = workManager()
        db.close()

        scheduler().onAppStart(workManager, this).join()

        assertThat(workManager.getWorkInfosForUniqueWork(StandingOrderScheduler.WORK_NAME).get()).hasSize(1)
    }
}
