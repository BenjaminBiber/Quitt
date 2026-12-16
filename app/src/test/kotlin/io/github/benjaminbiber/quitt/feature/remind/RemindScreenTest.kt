package io.github.benjaminbiber.quitt.feature.remind

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.core.content.IntentCompat
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.settings.PaymentDetails
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.xmlpull.v1.XmlPullParser

/** Seite „Erinnern“ mit echtem ViewModel, Datenbank und FileProvider. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class RemindScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val shareFolder = File(context.cacheDir, "share")
    private val navigator = RecordingNavigator()
    private lateinit var db: QuittDatabase
    private lateinit var people: Fixtures.People
    private lateinit var viewModel: RemindViewModel

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        people = runBlocking {
            Fixtures.insertMockup(RoomPersonRepository(db, Fixtures.clock), RoomEntryRepository(db, Fixtures.clock))
        }
    }

    @After
    fun tearDown() = db.close()

    private fun show(person: PersonId = people.lena, payment: PaymentDetails = RemindSamples.payment) {
        viewModel = RemindViewModel(
            SavedStateHandle(mapOf("personId" to person.value)),
            RoomPersonRepository(db, Fixtures.clock),
            RoomEntryRepository(db, Fixtures.clock),
            RemindSamples.FakeSettings(payment),
            TestReminderSharer(context),
        )
        compose.setContent { QuittTheme { RemindScreen(navigator, person, viewModel) } }
        await { viewModel.state.value != RemindState.Loading }
        compose.waitForIdle()
    }

    /** Room und Dateien arbeiten auf echten Threads, ihre Ergebnisse kommen über den Main-Looper. */
    private fun await(condition: () -> Boolean) = compose.waitUntil(TIMEOUT) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    /** Tippt „Teilen“ und liefert den Auftrag aus dem Teilen-Menü. */
    private fun share(): Intent {
        val app = shadowOf(ApplicationProvider.getApplicationContext<Application>())
        compose.onNodeWithText("Teilen").performClick()
        var chooser: Intent? = null
        await {
            chooser = app.nextStartedActivity
            chooser != null
        }
        assertThat(chooser?.action).isEqualTo(Intent.ACTION_CHOOSER)
        return checkNotNull(IntentCompat.getParcelableExtra(chooser!!, Intent.EXTRA_INTENT, Intent::class.java))
    }

    private fun Intent.image(): Uri? = IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java)

    @Test
    fun `Teilen startet ACTION_SEND mit Text und lesbarem GiroCode`() {
        shareFolder.mkdirs()
        File(shareFolder, "alt.png").writeText("alt")
        show()

        val intent = share()

        assertThat(intent.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(intent.type).isEqualTo("image/png")
        assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION).isNotEqualTo(0)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().replace(' ', ' ')
        assertThat(text).startsWith(
            "Hey Lena, kleine Erinnerung: Da sind noch 96,40 € offen (Handyvertrag, Hüttenwochenende, Festivalticket).",
        )
        assertThat(text).contains("https://paypal.me/maxmuster/96.40EUR")
        val uri = checkNotNull(intent.image())
        assertThat(uri.authority).isEqualTo("${context.packageName}.share")
        val bitmap = context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
        assertThat(readQrCode(bitmap).text).isEqualTo(
            "BCD\n002\n1\nSCT\n\nMax Muster\nDE89370400440532013000\nEUR96.40\n\n\n" +
                "Quitt: Handyvertrag, Hüttenwochenende, Festivalticket",
        )
        assertThat(shareFolder.list()!!.toList()).containsExactly(uri.lastPathSegment)
    }

    @Test
    fun `FileProvider gibt nur den Ordner cache share frei`() {
        val provider = checkNotNull(
            context.packageManager.resolveContentProvider("${context.packageName}.share", PackageManager.GET_META_DATA),
        )
        assertThat(provider.exported).isFalse()
        assertThat(provider.grantUriPermissions).isTrue()

        val paths = mutableListOf<String>()
        context.resources.getXml(provider.metaData.getInt("android.support.FILE_PROVIDER_PATHS")).use { xml ->
            while (xml.next() != XmlPullParser.END_DOCUMENT) {
                if (xml.eventType == XmlPullParser.START_TAG && xml.depth == 2) {
                    paths += "${xml.name}:${xml.getAttributeValue(null, "path")}"
                }
            }
        }
        assertThat(paths).containsExactly("cache-path:share/")
    }

    @Test
    fun `ohne Schalter nur der Text, auch der selbst geänderte`() {
        show()
        compose.onNodeWithText("GiroCode mitschicken").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("Denkst du an die Hütte?")

        val intent = share()

        assertThat(intent.type).isEqualTo("text/plain")
        assertThat(intent.image()).isNull()
        assertThat(intent.getStringExtra(Intent.EXTRA_TEXT)).isEqualTo("Denkst du an die Hütte?")
    }

    @Test
    fun `ohne Zahlungsdaten fehlen QR und Link, der Rest funktioniert`() {
        show(payment = PaymentDetails.EMPTY)
        compose.onAllNodesWithContentDescription("GiroCode", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("GiroCode mitschicken").assertCountEquals(0)
        compose.onNodeWithText("IBAN hinterlegen, dann kann Lena einfach scannen").performScrollTo().performClick()
        assertThat(navigator.opened).containsExactly(Route.PaymentDetailsEditor)

        val intent = share()

        assertThat(intent.type).isEqualTo("text/plain")
        assertThat(intent.getStringExtra(Intent.EXTRA_TEXT)).contains("96,40")
        assertThat(intent.getStringExtra(Intent.EXTRA_TEXT)).doesNotContain("paypal.me")
        assertThat(intent.getStringExtra(Intent.EXTRA_TEXT)).doesNotContain("IBAN")
    }

    @Test
    fun `Tonlage wechselt den Text, Verwerfen holt den Vorschlag zurück`() {
        show()
        compose.onNodeWithText("Kurz").performClick()
        compose.onNodeWithText("Hi Lena, noch offen", substring = true).assertExists()
        compose.onNode(hasSetTextAction()).performTextReplacement("Eigener Text")
        compose.onNodeWithText("Eigener Text").assertExists()
        compose.onNodeWithText("Änderungen verwerfen").performClick()
        compose.onNodeWithText("Hi Lena, noch offen", substring = true).assertExists()
    }

    @Test
    fun `bei negativem Saldo zurück zur Person`() {
        show(person = people.tom)
        await { navigator.backs == 1 }
    }

    @Test
    fun `bei Saldo null zurück zur Person`() {
        val anna = runBlocking { RoomPersonRepository(db, Fixtures.clock).create("Anna Berg") }
        show(person = anna)
        await { navigator.backs == 1 }
    }

    private class RecordingNavigator : QuittNavigator {
        val opened = mutableListOf<Route>()
        var backs = 0

        override fun open(route: Route) {
            opened += route
        }

        override fun back() {
            backs++
        }

        override fun finishPicking(ids: List<PersonId>) = Unit
        override val pickedPersons = MutableStateFlow<List<PersonId>?>(null)
        override fun consumePickedPersons() = Unit
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
