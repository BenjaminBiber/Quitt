package io.github.benjaminbiber.quitt.feature.loan

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.loan.LoanPeriod
import io.github.benjaminbiber.quitt.core.loan.LoanTerm
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Test

class LoanDraftTest {
    private val day = LocalDate.of(2026, 12, 16)
    private val ready = LoanDraft(lentOn = day, personId = PersonId(1), title = "Bohrmaschine")

    @Test
    fun `ohne Person, ohne Titel und Foto oder mit Rückgabe vor dem Verleihen fehlt etwas`() {
        assertThat(ready.problem).isNull()
        assertThat(ready.copy(personId = null).problem).isEqualTo(LoanProblem.NO_PERSON)
        assertThat(ready.copy(title = "  ").problem).isEqualTo(LoanProblem.NO_THING)
        assertThat(ready.copy(title = "", photoUri = "file:///foto.jpg").problem).isNull()
        assertThat(ready.copy(term = LoanTerm.Until(day.minusDays(1))).problem)
            .isEqualTo(LoanProblem.DUE_BEFORE_LENT)
        assertThat(ready.copy(term = LoanTerm.Until(day)).problem).isNull()
    }

    @Test
    fun `eine feste Frist wandert mit dem Tag des Verleihens, ein fester Tag nicht`() {
        val twoWeeks = ready.copy(term = LoanTerm.For(LoanPeriod.TWO_WEEKS))
        val until = ready.copy(term = LoanTerm.Until(LocalDate.of(2027, 1, 5)))

        assertThat(twoWeeks.copy(lentOn = day.minusDays(4)).dueOn).isEqualTo(LocalDate.of(2026, 12, 26))
        assertThat(until.copy(lentOn = day.minusDays(4)).dueOn).isEqualTo(LocalDate.of(2027, 1, 5))
        assertThat(ready.dueOn).isNull()
    }

    @Test
    fun `Titel und Grund werden beim Speichern getrimmt, aus einer Leihe wird wieder derselbe Entwurf`() {
        val draft = ready.copy(
            title = " Bohrmaschine ",
            reason = " Regal ",
            direction = LoanDirection.BORROWED,
            term = LoanTerm.For(LoanPeriod.ONE_MONTH),
        )
        val new = draft.toNew()

        assertThat(new.title).isEqualTo("Bohrmaschine")
        assertThat(new.reason).isEqualTo("Regal")
        assertThat(new.dueOn).isEqualTo(LocalDate.of(2027, 1, 16))
        val loan = LoanSamples.loan(1, "x").copy(
            personId = new.personId,
            direction = new.direction,
            title = new.title,
            reason = new.reason,
            lentOn = new.lentOn,
            dueOn = new.dueOn,
        )
        assertThat(LoanDraft.of(loan)).isEqualTo(draft.copy(title = "Bohrmaschine", reason = "Regal"))
    }

    @Test
    fun `Ändern lässt Rückgabe und Anlagezeit stehen`() {
        val returned = LoanSamples.all[3]

        val changed = LoanDraft.of(returned).copy(title = "Leinwand").applyTo(returned)

        assertThat(changed).isEqualTo(returned.copy(title = "Leinwand"))
    }

    @Test
    fun `der Entwurf übersteht den Weg durch JSON`() {
        listOf(
            ready,
            ready.copy(personId = null, photoUri = "file:///foto.jpg", term = LoanTerm.For(LoanPeriod.THREE_MONTHS)),
            ready.copy(term = LoanTerm.Until(LocalDate.of(2027, 2, 1)), direction = LoanDirection.BORROWED),
        ).forEach { draft ->
            val json = Json.encodeToString(SavedLoanDraft.of(draft))
            assertThat(Json.decodeFromString<SavedLoanDraft>(json).toDraft()).isEqualTo(draft)
        }
    }
}
