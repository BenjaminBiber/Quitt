package io.github.benjaminbiber.quitt.contacts

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContactSyncTest {
    private lateinit var db: QuittDatabase
    private lateinit var persons: PersonRepository
    private val source = FakeContactsSource()

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        persons = RoomPersonRepository(db, Fixtures.clock)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun all() = persons.observeAll(includeArchived = true).first().map { it.person }

    @Test
    fun `frischt Name und Foto verknüpfter Personen auf`() = runTest {
        persons.upsertFromContact(DeviceContact("lena", "Lena M.", null, "0151 2345678"))
        source.contacts = listOf(DeviceContact("lena", "Lena Maurer", "content://fotos/lena", "0151 2345678"))

        val changed = ContactSync(source, persons).refresh()

        assertThat(changed).isEqualTo(1)
        val lena = all().single()
        assertThat(lena.name).isEqualTo("Lena Maurer")
        assertThat(lena.photoUri).isEqualTo("content://fotos/lena")
    }

    @Test
    fun `fehlt der Kontakt, bleibt die Person unverändert und nichts wird gelöscht`() = runTest {
        persons.upsertFromContact(DeviceContact("lena", "Lena Maurer", "content://fotos/lena", null))
        persons.create("Tom Kern")
        source.contacts = emptyList()

        val changed = ContactSync(source, persons).refresh()

        assertThat(changed).isEqualTo(0)
        assertThat(all().map { it.name }).containsExactly("Lena Maurer", "Tom Kern")
        assertThat(all().first { it.name == "Lena Maurer" }.photoUri).isEqualTo("content://fotos/lena")
    }

    @Test
    fun `ein Fehler im Adressbuch beim Start bleibt ohne Folgen`() = runTest {
        persons.upsertFromContact(DeviceContact("lena", "Lena Maurer", null, null))
        val broken = object : ContactsSource by source {
            override fun hasPermission(): Boolean = throw SecurityException("Zugriff entzogen")
        }

        // Ein unbehandelter Fehler ließe runTest scheitern.
        ContactSync(broken, persons).onAppStart(this).join()

        assertThat(all().single().name).isEqualTo("Lena Maurer")
    }

    @Test
    fun `ein selbst vergebener Name bleibt, das Foto wird trotzdem aufgefrischt`() = runTest {
        persons.upsertFromContact(DeviceContact("lena", "Lena Maurer", null, null))
        persons.update(all().single().copy(name = "Leni", nameEdited = true))
        source.contacts = listOf(DeviceContact("lena", "Lena Maurer", "content://fotos/lena", null))

        ContactSync(source, persons).refresh()

        assertThat(all().single().name).isEqualTo("Leni")
        assertThat(all().single().photoUri).isEqualTo("content://fotos/lena")
    }

    @Test
    fun `heißt der Kontakt wieder wie die Person, folgt sie ihm von da an`() = runTest {
        persons.upsertFromContact(DeviceContact("lena", "Lena Maurer", null, null))
        persons.update(all().single().copy(name = "Leni", nameEdited = true))
        source.contacts = listOf(DeviceContact("lena", "Leni", null, null))
        ContactSync(source, persons).refresh()
        source.contacts = listOf(DeviceContact("lena", "Lena Seidl", null, null))

        ContactSync(source, persons).refresh()

        assertThat(all().single().name).isEqualTo("Lena Seidl")
    }

    @Test
    fun `ohne Berechtigung ändert sich nichts`() = runTest {
        persons.upsertFromContact(DeviceContact("lena", "Lena M.", null, null))
        source.contacts = listOf(DeviceContact("lena", "Lena Maurer", null, null))
        source.permission = false

        assertThat(ContactSync(source, persons).refresh()).isEqualTo(0)
        assertThat(all().single().name).isEqualTo("Lena M.")
    }
}
