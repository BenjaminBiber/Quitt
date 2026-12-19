package io.github.benjaminbiber.quitt.feature.loan

import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.loan.LoanTerm
import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.data.model.NewLoan
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.LocalDate

/**
 * Was im Editor „Verleihen“ gerade eingegeben ist, ohne Android. [photoUri] ist schon die verkleinerte Kopie im
 * Speicher der App, nie die Adresse aus Kamera oder Galerie.
 */
data class LoanDraft(
    val lentOn: LocalDate,
    val personId: PersonId? = null,
    val direction: LoanDirection = LoanDirection.LENT,
    val title: String = "",
    val reason: String = "",
    val photoUri: String? = null,
    val term: LoanTerm = LoanTerm.Open,
) {
    /** Rückgabetag; eine feste Frist rechnet ab [lentOn]. */
    val dueOn: LocalDate? get() = term.dueDate(lentOn)

    val problem: LoanProblem?
        get() {
            val due = dueOn
            return when {
                personId == null -> LoanProblem.NO_PERSON
                title.isBlank() && photoUri == null -> LoanProblem.NO_THING
                due != null && due < lentOn -> LoanProblem.DUE_BEFORE_LENT
                else -> null
            }
        }

    /** Nur aufrufen, wenn [problem] `null` ist. */
    fun toNew(): NewLoan {
        check(problem == null) { "Noch nicht vollständig: $problem" }
        return NewLoan(
            personId = checkNotNull(personId),
            direction = direction,
            title = title.trim(),
            reason = reason.trim(),
            photoUri = photoUri,
            lentOn = lentOn,
            dueOn = dueOn,
        )
    }

    /** Ändert alles Eingegebene; id, Rückgabe und createdAt bleiben. */
    fun applyTo(loan: Loan): Loan {
        val new = toNew()
        return loan.copy(
            personId = new.personId,
            direction = new.direction,
            title = new.title,
            reason = new.reason,
            photoUri = new.photoUri,
            lentOn = new.lentOn,
            dueOn = new.dueOn,
        )
    }

    companion object {
        fun of(loan: Loan): LoanDraft = LoanDraft(
            lentOn = loan.lentOn,
            personId = loan.personId,
            direction = loan.direction,
            title = loan.title,
            reason = loan.reason,
            photoUri = loan.photoUri,
            term = LoanTerm.of(loan.lentOn, loan.dueOn),
        )
    }
}
