package io.github.benjaminbiber.quitt.feature.remind

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader

/** Liest einen QR-Code aus einem Bild zurück, wie es eine Banking-App täte. */
fun readQrCode(bitmap: Bitmap): Result {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
    return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)), mapOf(DecodeHintType.TRY_HARDER to true))
}

/** Leicht gedreht und vergrößert, auf der Farbe des Randes: so sieht eine Kamera den Bildschirm. */
fun asSeenByCamera(screen: Bitmap): Bitmap {
    val size = screen.width * 2
    val photo = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    photo.eraseColor(screen.getPixel(0, 0))
    Canvas(photo).apply {
        translate(size / 2f, size / 2f)
        rotate(3f)
        scale(1.3f, 1.3f)
        drawBitmap(screen, -screen.width / 2f, -screen.height / 2f, Paint(Paint.FILTER_BITMAP_FLAG))
    }
    return photo
}
