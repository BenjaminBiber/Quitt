package io.github.benjaminbiber.quitt.feature.loan

import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.loan.LoanPeriod
import io.github.benjaminbiber.quitt.core.loan.LoanTerm
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.LocalDate
import kotlinx.serialization.Serializable

/**
 * [LoanDraft] in einer Form, die als JSON im `SavedStateHandle` den Prozesstod übersteht. Den braucht es hier
 * besonders: Während die Kamera offen ist, beendet Android die App gern.
 */
@Serializable
internal data class SavedLoanDraft(
    val lentEpochDay: Long,
    val personId: Long?,
    val direction: LoanDirection,
    val title: String,
    val reason: String,
    val photoUri: String?,
    val period: LoanPeriod? = null,
    val untilEpochDay: Long? = null,
) {
    fun toDraft(): LoanDraft = LoanDraft(
        lentOn = LocalDate.ofEpochDay(lentEpochDay),
        personId = personId?.let(::PersonId),
        direction = direction,
        title = title,
        reason = reason,
        photoUri = photoUri,
        term = when {
            period != null -> LoanTerm.For(period)
            untilEpochDay != null -> LoanTerm.Until(LocalDate.ofEpochDay(untilEpochDay))
            else -> LoanTerm.Open
        },
    )

    companion object {
        fun of(draft: LoanDraft): SavedLoanDraft {
            val term = draft.term
            return SavedLoanDraft(
                lentEpochDay = draft.lentOn.toEpochDay(),
                personId = draft.personId?.value,
                direction = draft.direction,
                title = draft.title,
                reason = draft.reason,
                photoUri = draft.photoUri,
                period = (term as? LoanTerm.For)?.period,
                untilEpochDay = (term as? LoanTerm.Until)?.date?.toEpochDay(),
            )
        }
    }
}
