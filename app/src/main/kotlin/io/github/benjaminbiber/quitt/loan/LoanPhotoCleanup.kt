package io.github.benjaminbiber.quitt.loan

import android.util.Log
import io.github.benjaminbiber.quitt.data.repo.LoanRepository
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Räumt beim Start Fotos weg, die zu keiner Leihe mehr gehören: gelöschte, ersetzte, nie gespeicherte. */
class LoanPhotoCleanup @Inject constructor(private val loans: LoanRepository) {
    /** In [scope] (nie auf dem Haupt-Thread). Ein Fehler hier beendet die App nicht. */
    fun onAppStart(scope: CoroutineScope): Job = scope.launch {
        try {
            loans.deleteUnusedPhotos()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Fotos beim Start nicht aufgeräumt", e)
        }
    }

    private companion object {
        const val TAG = "LoanPhotoCleanup"
    }
}
