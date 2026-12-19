package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.NewLoan
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.loan.LoanPhotos
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomLoanRepository(
    database: QuittDatabase,
    private val clock: Clock,
    private val photos: LoanPhotos = LoanPhotos.None,
) : LoanRepository {
    private val dao = database.loanDao()

    override fun observeOpen(): Flow<List<Loan>> = dao.observeOpen().map { rows -> rows.map { it.toModel() } }

    override fun observeForPerson(id: PersonId): Flow<List<Loan>> =
        dao.observeForPerson(id.value).map { rows -> rows.map { it.toModel() } }

    override suspend fun get(id: LoanId): Loan? = dao.getById(id.value)?.toModel()

    override suspend fun add(loan: NewLoan): LoanId = LoanId(dao.insert(loan.toEntity(clock.instant())))

    override suspend fun update(loan: Loan) = dao.update(loan.toEntity())

    override suspend fun markReturned(id: LoanId, on: LocalDate?) = dao.setReturned(id.value, on?.toEpochDay())

    override suspend fun delete(id: LoanId) = dao.deleteById(id.value)

    override suspend fun deleteUnusedPhotos() =
        photos.retainOnly(keepSince = clock.instant().minus(PHOTO_GRACE)) { dao.photoUris() }

    private companion object {
        val PHOTO_GRACE: Duration = Duration.ofDays(1)
    }
}
