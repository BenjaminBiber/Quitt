package io.github.benjaminbiber.quitt.contacts

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class AndroidContactsSourceTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var provider: FakeContactsProvider
    private lateinit var source: AndroidContactsSource

    @Before
    fun setUp() {
        provider = Robolectric.buildContentProvider(FakeContactsProvider::class.java)
            .create(ProviderInfo().apply { authority = ContactsContract.AUTHORITY })
            .get()
        source = AndroidContactsSource(app, UnconfinedTestDispatcher())
    }

    @Test
    fun `liest Kontakte mit Name, Foto und bevorzugt der Mobilnummer`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS)

        val all = source.all()

        assertThat(all.map { it.name }).containsExactly("Jonas Seidl", "Lena Maurer").inOrder()
        assertThat(all.first { it.lookupKey == "lena" }).isEqualTo(
            DeviceContact("lena", "Lena Maurer", "content://fotos/lena", "0151 2345678"),
        )
        assertThat(all.first { it.lookupKey == "jonas" }.phone).isNull()
    }

    @Test
    fun `Kontakte ohne Namen fehlen`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS)

        assertThat(source.all().map { it.lookupKey }).doesNotContain("leer")
    }

    @Test
    fun `fragt Nummern einmal für alle statt je Kontakt ab`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS)

        source.all()

        assertThat(provider.queries).hasSize(2)
        assertThat(provider.queries.first { it.contains("phones") }).isEqualTo(Phone.CONTENT_URI.toString())
    }

    @Test
    fun `sortiert nach dem Sortierschlüssel des Adressbuchs`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS)

        source.all()

        assertThat(provider.sortOrders).contains(Contacts.SORT_KEY_PRIMARY)
    }

    @Test
    fun `ohne Berechtigung bleibt die Liste leer`() = runTest {
        shadowOf(app).denyPermissions(Manifest.permission.READ_CONTACTS)

        assertThat(source.hasPermission()).isFalse()
        assertThat(source.all()).isEmpty()
        assertThat(source.byLookupKeys(listOf("lena"))).isEmpty()
        assertThat(provider.queries).isEmpty()
    }

    @Test
    fun `Ergebnis der Systemauswahl lässt sich ohne Berechtigung lesen`() = runTest {
        shadowOf(app).denyPermissions(Manifest.permission.READ_CONTACTS)

        val contact = source.fromPickResult(Uri.withAppendedPath(Contacts.CONTENT_LOOKUP_URI, "lena"))

        assertThat(contact?.name).isEqualTo("Lena Maurer")
        assertThat(contact?.lookupKey).isEqualTo("lena")
        assertThat(contact?.photoUri).isEqualTo("content://fotos/lena")
    }

    @Test
    fun `byLookupKeys liefert nur vorhandene Kontakte`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS)

        val found = source.byLookupKeys(listOf("lena", "weg"))

        assertThat(found.keys).containsExactly("lena")
    }
}

/** Erfundenes Adressbuch: Lena mit Foto und zwei Nummern, Jonas ohne Nummer, ein Kontakt ohne Namen. */
class FakeContactsProvider : ContentProvider() {
    val queries = mutableListOf<String>()
    val sortOrders = mutableListOf<String?>()

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        queries += uri.toString()
        sortOrders += sortOrder
        val columns = projection ?: emptyArray()
        val cursor = MatrixCursor(columns)
        val rows: List<Map<String, Any?>> = when {
            uri.toString().startsWith(Phone.CONTENT_URI.toString()) -> PHONES
            uri.toString().startsWith(Contacts.CONTENT_LOOKUP_URI.toString()) ->
                CONTACTS.filter { it[Contacts.LOOKUP_KEY] == uri.lastPathSegment }
            else -> CONTACTS
        }
        rows.forEach { row -> cursor.addRow(columns.map { row[it] }) }
        return cursor
    }

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        0

    private companion object {
        val CONTACTS = listOf(
            contact("jonas", "Jonas Seidl", null),
            contact("lena", "Lena Maurer", "content://fotos/lena"),
            contact("leer", null, null),
        )
        val PHONES = listOf(
            phone("lena", "089 123456", Phone.TYPE_HOME),
            phone("lena", "0151 2345678", Phone.TYPE_MOBILE),
        )

        fun contact(key: String, name: String?, photo: String?) = mapOf(
            Contacts.LOOKUP_KEY to key,
            Contacts.DISPLAY_NAME_PRIMARY to name,
            Contacts.PHOTO_URI to photo,
        )

        fun phone(key: String, number: String, type: Int) = mapOf(
            Phone.LOOKUP_KEY to key,
            Phone.NUMBER to number,
            Phone.TYPE to type,
            Phone.IS_SUPER_PRIMARY to 0,
        )
    }
}
