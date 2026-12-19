package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.NewLoan
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface LoanRepository {
    /** Was noch nicht zurück ist, von allen Personen, am längsten weg zuerst. */
    fun observeOpen(): Flow<List<Loan>>

    /** Offene und zurückgegebene einer Person, zuletzt verliehen zuerst. */
    fun observeForPerson(id: PersonId): Flow<List<Loan>>

    suspend fun get(id: LoanId): Loan?

    suspend fun add(loan: NewLoan): LoanId

    /** Ändert alles außer id und createdAt. */
    suspend fun update(loan: Loan)

    /** Zurück am [on]; `null` heißt: doch noch nicht zurück. */
    suspend fun markReturned(id: LoanId, on: LocalDate?)

    /** Das Foto verschwindet beim nächsten Aufräumen, siehe [deleteUnusedPhotos]. */
    suspend fun delete(id: LoanId)

    /**
     * Löscht Fotokopien, die zu keiner Leihe mehr gehören. Kopien vom letzten Tag bleiben: Sie gehören vielleicht zu
     * einem Editor, der nach dem Neustart der App noch offen ist.
     */
    suspend fun deleteUnusedPhotos()
}
