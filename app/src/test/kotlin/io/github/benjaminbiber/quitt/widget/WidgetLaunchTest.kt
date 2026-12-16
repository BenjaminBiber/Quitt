package io.github.benjaminbiber.quitt.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.MainActivity
import io.github.benjaminbiber.quitt.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser

/** Startet die echte App mit den Intents von Widget und Kurzbefehl. */
@RunWith(AndroidJUnit4::class)
class WidgetLaunchTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val mainActivity = ComponentName(context, MainActivity::class.java)

    /** Liest den Intent so, wie das System `shortcuts.xml` liest. */
    private fun shortcutIntent(): Intent {
        val activity = context.packageManager.getActivityInfo(mainActivity, PackageManager.GET_META_DATA)
        assertThat(activity.metaData.getInt("android.app.shortcuts")).isEqualTo(R.xml.shortcuts)
        val parser = context.resources.getXml(R.xml.shortcuts)
        while (!(parser.eventType == XmlPullParser.START_TAG && parser.name == "intent")) parser.next()
        return Intent.parseIntent(context.resources, parser, parser)
    }

    private fun assertEditorOpens(intent: Intent) = ActivityScenario.launch<MainActivity>(intent).use {
        compose.onNodeWithContentDescription("Zurück").assertIsDisplayed()
        // „Anschreiben“ steht als Titel und auf dem Knopf.
        compose.onAllNodesWithText("Anschreiben").onFirst().assertIsDisplayed()
    }

    @Test
    fun `der Kurzbefehl zielt auf das installierte Paket und öffnet den Editor`() {
        val intent = shortcutIntent()
        assertThat(intent.component).isEqualTo(mainActivity)

        // Statische Kurzbefehle startet das System immer mit diesen Flags.
        assertEditorOpens(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    }

    @Test
    fun `das Plus öffnet den Editor`() {
        assertEditorOpens(WidgetIntents.newEntry(context))
    }

    @Test
    fun `Antippen öffnet die Übersicht`() {
        ActivityScenario.launch<MainActivity>(WidgetIntents.overview(context)).use {
            compose.onNodeWithText("Übersicht").assertIsDisplayed()
        }
    }
}
