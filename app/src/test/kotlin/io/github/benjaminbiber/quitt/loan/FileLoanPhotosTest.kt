package io.github.benjaminbiber.quitt.loan

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.core.net.toFile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.standing.MutableClock
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class)
class FileLoanPhotosTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val clock = MutableClock(Fixtures.today.atTime(10, 0))
    private val photos = FileLoanPhotos(app, UnconfinedTestDispatcher(), clock)

    private fun jpeg(width: Int, height: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.toByteArray()
        }
    }

    private fun source(name: String, bytes: ByteArray): String =
        Uri.fromFile(File(app.cacheDir, name).apply { writeBytes(bytes) }).toString()

    private fun size(bytes: ByteArray): Pair<Int, Int> {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        return bounds.outWidth to bounds.outHeight
    }

    private fun copies() = File(app.filesDir, "loan-photos").list().orEmpty().toList()

    @Test
    fun `ein großes Foto wird auf 1024 Pixel verkleinert und im eigenen Ordner abgelegt`() = runTest {
        val address = checkNotNull(photos.keep(source("gross.jpg", jpeg(3000, 1500))))

        assertThat(Uri.parse(address).toFile().parentFile?.name).isEqualTo("loan-photos")
        assertThat(size(checkNotNull(photos.read(address)))).isEqualTo(1024 to 512)
    }

    @Test
    fun `ein kleines Foto bleibt so groß, gleiches Bild ergibt dieselbe Adresse`() = runTest {
        val small = source("klein.jpg", jpeg(400, 300))

        val first = photos.keep(small)
        val second = photos.keep(small)

        assertThat(first).isEqualTo(second)
        assertThat(size(checkNotNull(photos.read(checkNotNull(first))))).isEqualTo(400 to 300)
        assertThat(copies()).hasSize(1)
    }

    @Test
    fun `Unlesbares und Fremdes wird abgelehnt`() = runTest {
        assertThat(photos.keep(source("kein.jpg", "kein Bild".encodeToByteArray()))).isNull()
        assertThat(photos.keep(Uri.fromFile(File(app.cacheDir, "fehlt.jpg")).toString())).isNull()
        assertThat(photos.store("kein Bild".encodeToByteArray())).isNull()
        val outside = source("fremd.jpg", jpeg(10, 10))
        assertThat(photos.read(outside)).isNull()
    }

    @Test
    fun `Aufräumen löscht nur alte Kopien, die niemand mehr braucht`() = runTest {
        val used = checkNotNull(photos.store(jpeg(20, 20)))
        val old = checkNotNull(photos.store(jpeg(30, 30)))
        clock.now = clock.now.plusDays(2)
        val fresh = checkNotNull(photos.store(jpeg(40, 40)))

        photos.retainOnly(keepSince = clock.instant().minus(Duration.ofDays(1))) { listOf(used) }

        assertThat(photos.read(used)).isNotNull()
        assertThat(photos.read(fresh)).isNotNull()
        assertThat(photos.read(old)).isNull()
    }
}
