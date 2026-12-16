package io.github.benjaminbiber.quitt.feature.insights

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.insights.InsightsCalculator
import io.github.benjaminbiber.quitt.core.insights.InsightsEntry
import io.github.benjaminbiber.quitt.core.insights.InsightsPeriod
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.components.GalleryPeople
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h1100dp-420dpi")
class InsightsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val december = YearMonth.of(2026, 12)
    private val months = mutableListOf<YearMonth>()
    private val periods = mutableListOf<InsightsPeriod>()
    private val opened = mutableListOf<PersonId>()
    private var added = 0

    private fun expense(month: Int, cents: Long, category: Category) =
        InsightsEntry(EntryKind.EXPENSE, Money(cents), category, LocalDate.of(2026, month, 10))

    /** Erfundene Ausgaben: 612,30 € in sechs Monaten, August ohne Buchung. */
    private val entries = listOf(
        expense(3, 74_00, Category.GIFT),
        expense(7, 96_00, Category.TRAVEL),
        expense(9, 58_50, Category.GROCERIES),
        expense(10, 180_79, Category.HOME),
        expense(11, 86_81, Category.FOOD),
        expense(11, 42_00, Category.LEISURE),
        expense(12, 62_40, Category.TRAVEL),
        expense(12, 69_31, Category.FOOD),
        expense(12, 12_00, Category.SUBSCRIPTION),
        expense(12, 4_49, Category.GIFT),
        InsightsEntry(EntryKind.REPAYMENT, Money(-424_60), Category.OTHER, LocalDate.of(2026, 10, 3)),
    )

    private fun content(period: InsightsPeriod = InsightsPeriod.SIX_MONTHS, selected: YearMonth? = null) =
        InsightsState.Content(
            period = period,
            selectedMonth = selected,
            insights = InsightsCalculator.calculate(entries, period.months(december), selected),
            open = GalleryPeople.balances(Fixtures.today).take(3),
            today = Fixtures.today,
        )

    private fun show(state: InsightsState, dark: Boolean = true) {
        compose.setContent {
            QuittTheme(darkTheme = dark) {
                InsightsContent(
                    state = state,
                    onPeriod = { periods += it },
                    onMonth = { months += it },
                    onPerson = { opened += it },
                    onAdd = { added++ },
                )
            }
        }
    }

    private fun capture(name: String) = compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")

    @Test
    fun `Bild dunkel`() {
        show(content())
        compose.onNodeWithContentDescription("612 Euro 30").assertIsDisplayed()
        compose.onNodeWithContentDescription("davon 424 Euro 60 zurück").assertIsDisplayed()
        capture("insights_dark")
    }

    @Test
    fun `Bild hell`() {
        show(content(), dark = false)
        capture("insights_light")
    }

    @Test
    fun `Bild mit gewähltem Monat dunkel`() {
        show(content(selected = december))
        capture("insights_month_dark")
    }

    @Test
    fun `Bild mit gewähltem Monat hell`() {
        show(content(selected = december), dark = false)
        capture("insights_month_light")
    }

    @Test
    fun `Bild leer dunkel`() {
        show(InsightsState.Empty)
        capture("insights_empty_dark")
    }

    @Test
    fun `Bild leer hell`() {
        show(InsightsState.Empty, dark = false)
        capture("insights_empty_light")
    }

    @Test
    @Config(qualifiers = "w411dp-h1600dp-420dpi", fontScale = 2f)
    fun `Bild mit Schriftgröße 200 Prozent`() {
        show(content(selected = december))
        capture("insights_font200")
    }

    @Test
    fun `zwölf Monate beginnen beim neuesten und bleiben breit genug zum Antippen`() {
        show(content(InsightsPeriod.TWELVE_MONTHS))

        compose.onNodeWithContentDescription("Dezember, 148 Euro 20")
            .assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        capture("insights_twelve_months")
        compose.onNodeWithContentDescription("Januar, 0 Euro").performScrollTo().performClick()
        compose.runOnIdle { assertThat(months).containsExactly(YearMonth.of(2026, 1)) }
    }

    @Test
    fun `TalkBack liest Monate mit Betrag und Auswahl, Kategorien mit Anteil`() {
        show(content(selected = december))

        compose.onNodeWithContentDescription("Dezember, 148 Euro 20").assertIsSelected()
        compose.onNodeWithContentDescription("August, 0 Euro").assertIsNotSelected()
        compose.onNodeWithContentDescription("Essen, 69 Euro 31, 47 %").assertExists()
        compose.onNodeWithText("ausgelegt im Dezember 2026").assertIsDisplayed()
    }

    @Test
    fun `Monat ohne Ausgabe sagt das`() {
        show(content(selected = YearMonth.of(2026, 8)))

        compose.onNodeWithText("Hier hast du nichts ausgelegt.").assertIsDisplayed()
    }

    @Test
    fun `Antippen meldet Zeitraum und Person`() {
        show(content())
        compose.onNodeWithText("Dieses Jahr").performClick()
        compose.onNodeWithText("Lena Maurer").performScrollTo().performClick()
        compose.runOnIdle {
            assertThat(periods).containsExactly(InsightsPeriod.THIS_YEAR)
            assertThat(opened).containsExactly(PersonId(1))
        }
    }

    @Test
    fun `leere Seite lädt zum Anschreiben ein`() {
        show(InsightsState.Empty)
        compose.onNodeWithText("Sobald du etwas anschreibst, siehst du hier, wohin dein Geld gewandert ist.")
            .assertIsDisplayed()
        compose.onNodeWithText("Anschreiben").performClick()
        compose.runOnIdle { assertThat(added).isEqualTo(1) }
    }
}
