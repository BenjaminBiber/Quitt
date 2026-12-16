package io.github.benjaminbiber.quitt

import androidx.hilt.work.HiltWorkerFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuittApplicationTest {
    @Test
    fun `startet WorkManager mit der Hilt-Fabrik`() {
        val app = ApplicationProvider.getApplicationContext<QuittApplication>()

        assertThat(app.workManagerConfiguration.workerFactory).isInstanceOf(HiltWorkerFactory::class.java)
        // Ohne Standard-Initializer holt sich WorkManager die Konfiguration aus der Application.
        assertThat(WorkManager.getInstance(app)).isNotNull()
    }
}
