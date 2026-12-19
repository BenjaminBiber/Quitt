package io.github.benjaminbiber.quitt.feature.loan

import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.loan.LoanPeriod
import io.github.benjaminbiber.quitt.core.loan.LoanTerm
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.components.GalleryPeople
import java.time.Instant
import java.time.LocalDate

/** Erfundenes Ausgeliehenes für Bilder und Tests, ohne Fotos. Personen wie in `GalleryPeople`. */
internal object LoanSamples {
    private val today = Fixtures.today
    private val created = Instant.parse("2026-01-01T10:00:00Z")

    fun loan(
        id: Long,
        title: String,
        person: Long = 1,
        direction: LoanDirection = LoanDirection.LENT,
        reason: String = "",
        lentOn: LocalDate = today,
        dueOn: LocalDate? = null,
        returnedOn: LocalDate? = null,
    ) = Loan(LoanId(id), PersonId(person), direction, title, reason, null, lentOn, dueOn, returnedOn, created)

    /** Lena hat die Bohrmaschine, Jonas das Zelt (überfällig), Toms Roman liegt bei mir, Annas Beamer ist zurück. */
    val all = listOf(
        loan(1, "Bohrmaschine", person = 1, reason = "Regal aufhängen", lentOn = today.minusDays(5)),
        loan(2, "Zelt", person = 2, lentOn = today.minusDays(24), dueOn = today.minusDays(3)),
        loan(
            3,
            "Roman",
            person = 3,
            direction = LoanDirection.BORROWED,
            lentOn = today.minusDays(10),
            dueOn = today.plusDays(18),
        ),
        loan(4, "Beamer", person = 4, lentOn = today.minusDays(40), returnedOn = today.minusDays(33)),
    )

    val open = all.filter { !it.isReturned }

    private val people = listOf(
        GalleryPeople.person(1, "Lena Maurer"),
        GalleryPeople.person(2, "Jonas Seidl"),
        GalleryPeople.person(3, "Tom Kern"),
    )

    /** Neuer Editor, nur die Person steht fest. */
    val fresh = LoanEditorState(
        draft = LoanDraft(lentOn = today, personId = PersonId(1)),
        today = today,
        people = people,
    )

    /** Ausgefüllt: Bohrmaschine an Lena, für den Umzug, zwei Wochen. */
    val filled = fresh.copy(
        draft = fresh.draft.copy(
            title = "Bohrmaschine",
            reason = "Für den Umzug",
            lentOn = today.minusDays(1),
            term = LoanTerm.For(LoanPeriod.TWO_WEEKS),
        ),
    )

    /** Ohne Person, ohne Titel: Speichern geht noch nicht. */
    val empty = fresh.copy(draft = LoanDraft(lentOn = today), people = people)

    /** Toms Roman ändern: geliehen, bis zu einem festen Tag. */
    val editing = all[2].let { loan ->
        LoanEditorState(draft = LoanDraft.of(loan), today = today, loan = loan, editing = true, people = people)
    }

    /** Annas Beamer ist zurück. */
    val returned = all[3].let { loan ->
        val anna = GalleryPeople.person(4, "Anna Weber")
        LoanEditorState(draft = LoanDraft.of(loan), today = today, loan = loan, editing = true, people = people + anna)
    }
}
