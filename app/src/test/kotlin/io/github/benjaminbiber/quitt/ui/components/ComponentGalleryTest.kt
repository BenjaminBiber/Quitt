package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Alle Bausteine als Bild, je einmal dunkel und hell, unter `src/test/screenshots/components_<name>_<theme>.png`.
 * Zum Ansehen und Vergleichen mit docs/design/mockup.png; die CI vergleicht nicht pixelgenau.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class ComponentGalleryTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private val dark = theme == "dark"

    private fun capture(name: String, fontScale: Float = 1f, content: @Composable () -> Unit) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                QuittTheme(darkTheme = dark) {
                    Box(
                        Modifier
                            .testTag(GALLERY)
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(vertical = 16.dp),
                    ) { content() }
                }
            }
        }
        compose.onNodeWithTag(GALLERY).captureRoboImage("src/test/screenshots/components_${name}_$theme.png")
    }

    @Test
    fun `Waage mit Übersicht wie in der Bildvorlage`() = capture("balancescale") {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Unterm Strich bekommst du",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RollingAmount(Money.of(148, 20), Modifier.padding(horizontal = 20.dp))
            BalanceScale(Money.of(187, 70), Money.of(39, 50), Modifier.width(352.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .offset(y = (-26).dp)
                    .padding(horizontal = 36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Total(Money.of(187, 70), "bekommst du")
                Total(Money.of(-39, 50), "schuldest du")
            }
        }
    }

    @Test
    fun `Waage gleich, leer, nach rechts und auf Gelb`() = capture("balancescale_states") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                BalanceScale(Money.of(42), Money.of(42), Modifier.weight(1f))
                BalanceScale(Money.ZERO, Money.ZERO, Modifier.weight(1f))
            }
            Row {
                BalanceScale(Money.of(20), Money.of(120), Modifier.weight(1f))
                Box(Modifier.weight(1f).background(MaterialTheme.colorScheme.primary)) {
                    BalanceScale(
                        Money.of(96, 40),
                        Money.of(96, 40),
                        Modifier.fillMaxWidth(),
                        colors = BalanceScaleDefaults.onIncomingColors(),
                    )
                }
            }
        }
    }

    @Test
    fun `Beträge mit und ohne Vorzeichen`() = capture("amounts") {
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AmountText(Money.of(96, 40))
                AmountText(Money.of(-39, 50))
                AmountText(Money.ZERO)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AmountText(Money.of(62, 40), signed = true)
                AmountText(Money.of(-10), signed = true)
                AmountText(Money.of(-20), signed = true, neutral = true)
            }
            AmountText(Money.of(11, 49), signed = true, style = MaterialTheme.typography.displaySmall)
            RollingAmount(
                Money.of(62, 40),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, lineHeight = 70.sp),
            )
            // Zu lang für die Breite: wird kleiner statt umzubrechen.
            RollingAmount(Money.of(987_654, 32), Modifier.width(240.dp))
        }
    }

    @Test
    fun `Zifferntastatur`() = capture("keypad") {
        AmountKeypad(onKey = {}, modifier = Modifier.padding(horizontal = 20.dp))
    }

    @Test
    fun `Personen mit Saldo`() = capture("personrows") {
        Column {
            SectionLabel("Offen", trailing = { Text("Nach Betrag") })
            PersonRows()
        }
    }

    @Test
    fun `Bilder von Personen`() = capture("avatars") {
        Row(
            Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PersonAvatar("Lena Maurer", null, size = 84.dp)
            listOf("Jonas Seidl", "Tom Kern", "Anna Weber", "Mia Roth", "Paul").forEach { PersonAvatar(it, null) }
            PersonAvatar("Lena Maurer", null, size = 24.dp)
        }
    }

    @Test
    fun `Kalenderblätter und Abschnitte`() = capture("datetiles") {
        Column {
            SectionLabel("Läuft automatisch")
            Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateTile(LocalDate.of(2026, 12, 16), highlighted = true)
                DateTile(LocalDate.of(2027, 1, 1))
                DateTile(LocalDate.of(2027, 1, 31))
                DateTile(LocalDate.of(2027, 3, 3))
            }
        }
    }

    @Test
    fun `Knöpfe`() = capture("buttons") {
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuittButton("Quitt machen", {}, Modifier.weight(1f), icon = Icons.Rounded.Check)
                QuittButton(
                    "Erinnern",
                    {},
                    Modifier.weight(1f),
                    icon = Icons.Rounded.NotificationsNone,
                    style = QuittButtonStyle.Secondary,
                )
            }
            QuittButton("Anschreiben", {}, Modifier.fillMaxWidth().height(58.dp))
            QuittButton("Buchen", {}, enabled = false)
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun `Chips mit Personen und Kategorien`() = capture("chips") {
        FlowRow(
            Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuittChip("Lena", true, {}, leading = { PersonAvatar("Lena Maurer", null, size = 24.dp) })
            QuittChip("Jonas", true, {}, leading = { PersonAvatar("Jonas Seidl", null, size = 24.dp) })
            QuittChip("Person", false, {}, leading = { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)) })
            Category.entries.forEachIndexed { index, category ->
                QuittChip(
                    text = stringResource(category.label),
                    selected = index == 0,
                    onClick = {},
                    leading = { Icon(category.icon, null, Modifier.size(20.dp)) },
                )
            }
        }
    }

    @Test
    fun `Umschalter`() = capture("segmented") {
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SegmentedChoice(listOf("Ich hab bezahlt", "Lena hat bezahlt"), selected = 0, onSelect = {})
            SegmentedChoice(listOf("Woche", "Monat", "Jahr"), selected = 1, onSelect = {})
        }
    }

    @Test
    fun `Leere Seite`() = capture("emptystate") {
        EmptyState(
            text = "Geteiltes Abo, Garage, Vereinsbeitrag: Was regelmäßig anfällt, bucht Quitt von selbst.",
            actionLabel = "Dauerauftrag",
            onAction = {},
        )
    }

    @Test
    fun `Seitenrahmen mit und ohne Zurück`() = capture("pagescaffold") {
        Column {
            Box(Modifier.height(120.dp)) {
                PageScaffold(title = "Quitt", onBack = null, actions = {
                    IconButton({}) { Icon(Icons.Rounded.Tune, null) }
                }) { padding -> Text("Inhalt", Modifier.padding(padding).padding(horizontal = 20.dp)) }
            }
            Box(Modifier.height(120.dp)) {
                PageScaffold(title = "Anschreiben", onBack = {}) { padding ->
                    Text("Inhalt", Modifier.padding(padding).padding(horizontal = 20.dp))
                }
            }
            Box(Modifier.height(80.dp)) {
                PageScaffold(title = null, onBack = {}, actions = {
                    IconButton({}) { Icon(Icons.Rounded.MoreVert, null) }
                }) {}
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    // Höheres Fenster, damit das Bild alles zeigt.
    @Config(qualifiers = "w392dp-h2000dp-420dpi")
    fun `Schriftgröße 200 Prozent schneidet nichts ab`() = capture("fontscale200", fontScale = 2f) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PersonRows()
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuittButton("Quitt machen", {}, Modifier.weight(1f), icon = Icons.Rounded.Check)
                    QuittButton("Erinnern", {}, Modifier.weight(1f), style = QuittButtonStyle.Secondary)
                }
                SegmentedChoice(listOf("Ich hab bezahlt", "Lena hat bezahlt"), selected = 0, onSelect = {})
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuittChip("Essen", true, {}, leading = { Icon(Category.FOOD.icon, null, Modifier.size(20.dp)) })
                    QuittChip("Heute", false, {})
                    DateTile(LocalDate.of(2026, 12, 16), highlighted = true)
                }
                RollingAmount(Money.of(1_148, 20))
                AmountKeypad(onKey = {})
            }
        }
    }

    @Composable
    private fun PersonRows() {
        val today = LocalDate.of(2026, 12, 16)
        Column {
            GalleryPeople.balances(today).forEach { PersonBalanceRow(it, today, onClick = {}) }
        }
    }

    @Composable
    private fun Total(amount: Money, label: String) {
        Column(Modifier.width(130.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AmountText(amount)
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    companion object {
        private const val GALLERY = "gallery"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("dark"), arrayOf("light"))
    }
}
