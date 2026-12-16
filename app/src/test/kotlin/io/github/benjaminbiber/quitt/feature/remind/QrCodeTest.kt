package io.github.benjaminbiber.quitt.feature.remind

import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.zxing.ResultMetadataType
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.payment.GiroCode
import io.github.benjaminbiber.quitt.core.payment.Iban
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QrCodeTest {
    private val iban = checkNotNull(Iban.parse("DE89 3704 0044 0532 0130 00"))

    @Test
    fun `GiroCode lässt sich aus dem Bild zurücklesen, Fehlerkorrektur M`() {
        val content =
            checkNotNull(GiroCode.content("Max Muster", iban, Money.of(96, 40), "Quitt: Hüttenwochenende"))

        val result = readQrCode(QrCode.bitmap(content, Color.BLACK, Color.WHITE))

        assertThat(result.text).isEqualTo(
            "BCD\n002\n1\nSCT\n\nMax Muster\nDE89370400440532013000\nEUR96.40\n\n\nQuitt: Hüttenwochenende",
        )
        assertThat(result.resultMetadata[ResultMetadataType.ERROR_CORRECTION_LEVEL]).isEqualTo("M")
    }

    @Test
    fun `auch der längste Inhalt ist lesbar`() {
        val content = checkNotNull(GiroCode.content("ü".repeat(70), iban, Money(99_999_999_999), "ß".repeat(140)))
        assertThat(readQrCode(QrCode.bitmap(content, Color.BLACK, Color.WHITE)).text).isEqualTo(content)
    }

    @Test
    fun `Ruhezone von vier Modulen ist frei`() {
        val bitmap = QrCode.bitmap("Quitt", Color.BLACK, Color.WHITE)
        val quiet = 4 * 16
        for (i in 0 until bitmap.width) {
            assertThat(bitmap.getPixel(i, quiet - 1)).isEqualTo(Color.WHITE)
            assertThat(bitmap.getPixel(quiet - 1, i)).isEqualTo(Color.WHITE)
        }
        assertThat(bitmap.getPixel(quiet, quiet)).isEqualTo(Color.BLACK)
    }
}
