package io.github.benjaminbiber.quitt.contacts

import android.app.Application
import android.net.Uri
import androidx.core.net.toFile
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class FileContactPhotosTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val photos = FileContactPhotos(app, UnconfinedTestDispatcher())
    private lateinit var db: QuittDatabase
    private lateinit var persons: RoomPersonRepository
    private val source = FakeContactsSource()

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        persons = RoomPersonRepository(db, Fixtures.clock, photos)
    }

    @After
    fun tearDown() = db.close()

    private fun serve(uri: String, content: String) = shadowOf(app.contentResolver)
        .registerInputStreamSupplier(Uri.parse(uri)) { ByteArrayInputStream(content.encodeToByteArray()) }

    private fun fail(uri: String, error: Exception) = shadowOf(app.contentResolver)
        .registerInputStreamSupplier(Uri.parse(uri)) { throw error }

    private suspend fun photoOfLena() = persons.observeAll(includeArchived = true).first().single().person.photoUri

    private fun copies() = File(app.filesDir, "contact-photos").list().orEmpty().toList()

    private fun lena(photo: String? = LENA) = DeviceContact("lena", "Lena Maurer", photo, null)

    @Test
    fun `gleiches Bild ergibt dieselbe Adresse, ein neues eine andere`() = runTest {
        serve(LENA, "alt")
        val first = photos.keep(LENA)
        assertThat(photos.keep(LENA)).isEqualTo(first)
        assertThat(first!!.toUri().toFile().readText()).isEqualTo("alt")

        serve(LENA, "neu")
        assertThat(photos.keep(LENA)).isNotEqualTo(first)
    }

    @Test
    fun `das Foto bleibt, wenn der Kontakt gelöscht wird`() = runTest {
        serve(LENA, "bild")
        persons.upsertFromContact(lena())
        source.contacts = emptyList()
        fail(LENA, FileNotFoundException("weg"))

        ContactSync(source, persons).refresh()

        assertThat(photoOfLena()!!.toUri().toFile().readText()).isEqualTo("bild")
    }

    @Test
    fun `Adressen aus 0_1_0 werden beim Auffrischen zur eigenen Kopie`() = runTest {
        RoomPersonRepository(db, Fixtures.clock).upsertFromContact(lena())
        serve(LENA, "bild")
        source.contacts = listOf(lena())

        assertThat(ContactSync(source, persons).refresh()).isEqualTo(1)

        assertThat(photoOfLena()).startsWith("file://")
        assertThat(ContactSync(source, persons).refresh()).isEqualTo(0)
    }

    @Test
    fun `ist das Foto nicht lesbar, bleibt das bisherige`() = runTest {
        serve(LENA, "bild")
        persons.upsertFromContact(lena())
        val before = photoOfLena()
        fail(LENA, SecurityException("keine Freigabe"))
        source.contacts = listOf(lena())

        ContactSync(source, persons).refresh()

        assertThat(photoOfLena()).isEqualTo(before)
        assertThat(copies()).hasSize(1)
    }

    @Test
    fun `ein neues Foto ersetzt das alte, ein entferntes verschwindet`() = runTest {
        serve(LENA, "alt")
        persons.upsertFromContact(lena())
        serve(LENA, "neu")
        source.contacts = listOf(lena())
        ContactSync(source, persons).refresh()
        assertThat(photoOfLena()!!.toUri().toFile().readText()).isEqualTo("neu")
        assertThat(copies()).hasSize(1)

        source.contacts = listOf(lena(photo = null))
        ContactSync(source, persons).refresh()

        assertThat(photoOfLena()).isNull()
        assertThat(copies()).isEmpty()
    }

    @Test
    fun `mit der Person verschwindet ihre Kopie, ein geteiltes Bild bleibt`() = runTest {
        serve(LENA, "gleich")
        serve(TOM, "gleich")
        val lena = persons.upsertFromContact(lena())
        val tom = persons.upsertFromContact(DeviceContact("tom", "Tom Kern", TOM, null))

        persons.delete(lena)
        assertThat(copies()).hasSize(1)

        persons.delete(tom)
        assertThat(copies()).isEmpty()
    }

    private companion object {
        const val LENA = "content://fotos/lena"
        const val TOM = "content://fotos/tom"
    }
}
