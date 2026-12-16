package io.github.benjaminbiber.quitt.feature.backup

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ViewModels
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.backup.BackupTestData
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import java.time.Clock
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class BackupViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var db: QuittDatabase
    private val viewModels = ViewModels()
    private lateinit var data: BackupTestData
    private lateinit var viewModel: BackupViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        data = BackupTestData(db, folder.root)
        viewModel = viewModels.keep(BackupViewModel(data.service, Fixtures.clock))
        runBlocking { data.insertEverything() }
    }

    @After
    fun tearDown() {
        viewModels.finish()
        db.close()
        Dispatchers.resetMain()
    }

    private suspend fun settled() = viewModel.state.first { !it.busy }

    private suspend fun saveAndClear() {
        viewModel.save(data.uri("a.json"))
        assertThat(settled().message).isEqualTo(BackupMessage.SAVED)
        db.backupDao().deletePersons()
    }

    @Test
    fun `schlägt Dateinamen mit dem heutigen Datum vor`() {
        assertThat(viewModel.fileName("json")).isEqualTo("quitt-2026-12-16.json")
    }

    @Test
    fun `erst die Vorschau, dann das Ersetzen`() = runBlocking {
        val before = data.rows()
        saveAndClear()

        viewModel.open(data.uri("a.json"))
        assertThat(settled().preview).isEqualTo(BackupPreview(persons = 3, entries = 11, date = "16. Dezember"))
        assertThat(db.backupDao().persons()).isEmpty()

        viewModel.confirmRestore()
        assertThat(settled()).isEqualTo(BackupState(message = BackupMessage.RESTORED))
        assertThat(data.rows()).isEqualTo(before)
    }

    @Test
    fun `Abbrechen ändert nichts, auch nicht durch spätes Bestätigen`() = runBlocking {
        saveAndClear()
        viewModel.open(data.uri("a.json"))
        settled()

        viewModel.cancelRestore()
        viewModel.confirmRestore()

        assertThat(settled()).isEqualTo(BackupState())
        assertThat(db.backupDao().persons()).isEmpty()
    }

    @Test
    fun `eine Sicherung aus einem anderen Jahr zeigt das Jahr`() = runBlocking {
        viewModel.save(data.uri("a.json"))
        settled()
        val later = viewModels.keep(BackupViewModel(data.service, Clock.offset(Fixtures.clock, Duration.ofDays(60))))

        later.open(data.uri("a.json"))

        assertThat(later.state.first { !it.busy }.preview?.date).isEqualTo("16. Dezember 2026")
    }

    @Test
    fun `Fehler beim Schreiben und Lesen werden gemeldet`() = runBlocking {
        viewModel.save(data.uri("fehlt/a.json"))
        assertThat(settled().message).isEqualTo(BackupMessage.WRITE_FAILED)
        viewModel.saveCsv(data.uri("fehlt/a.csv"))
        assertThat(settled().message).isEqualTo(BackupMessage.WRITE_FAILED)

        data.file("b.json").writeText("{}")
        viewModel.open(data.uri("b.json"))
        assertThat(settled()).isEqualTo(BackupState(message = BackupMessage.NOT_A_BACKUP))
    }

    @Test
    fun `scheitert das Ersetzen, sagt die Seite, dass nichts verändert ist`() = runBlocking {
        viewModel.save(data.uri("a.json"))
        settled()
        val before = data.rows()
        viewModel.open(data.uri("a.json"))
        settled()
        db.openHelper.writableDatabase.execSQL(
            "CREATE TEMP TRIGGER fail BEFORE INSERT ON entries BEGIN SELECT RAISE(ABORT, 'Testfehler'); END",
        )

        viewModel.confirmRestore()

        assertThat(settled().message).isEqualTo(BackupMessage.RESTORE_FAILED)
        assertThat(data.rows()).isEqualTo(before)
    }
}
