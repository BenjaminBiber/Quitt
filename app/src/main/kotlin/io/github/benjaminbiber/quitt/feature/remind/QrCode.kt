package io.github.benjaminbiber.quitt.feature.remind

import android.graphics.Bitmap
import androidx.annotation.ColorInt
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Zeichnet QR-Codes auf dem Gerät, ohne Dienst im Netz. */
object QrCode {
    private const val MODULE_PIXELS = 16

    /** Ruhezone laut Norm: vier Module rundum. */
    private const val QUIET_ZONE = 4

    private val hints = mapOf(
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.MARGIN to QUIET_ZONE,
    )

    /** Bild samt Ruhezone. [ink] muss deutlich dunkler sein als [paper], sonst scheitern Scanner. */
    fun bitmap(content: String, @ColorInt ink: Int, @ColorInt paper: Int): Bitmap {
        // Größe 0: genau ein Punkt je Modul, vergrößert wird danach ohne Unschärfe.
        val modules = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
        val size = modules.width * MODULE_PIXELS
        val pixels = IntArray(size * size) { index ->
            if (modules[index % size / MODULE_PIXELS, index / size / MODULE_PIXELS]) ink else paper
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }
}
