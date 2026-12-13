package com.belgetara.app.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import com.belgetara.app.data.local.ImageFilterType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Cihaz üzerinde görüntü filtreleme (Orijinal, Siyah-Beyaz, Gri Tonlama, Renkli İyileştirme)
 * ve 90° döndürme işlemleri.
 */
object ImageProcessor {

    suspend fun processPage(
        originalPath: String,
        outputFile: File,
        filterType: ImageFilterType,
        rotationDegrees: Int
    ): File = withContext(Dispatchers.IO) {
        val raw = BitmapFactory.decodeFile(originalPath)
            ?: throw IllegalStateException("Görsel okunamadı: $originalPath")

        val rotated = if (rotationDegrees % 360 != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it != raw) raw.recycle()
            }
        } else {
            raw
        }

        val filtered = when (filterType) {
            ImageFilterType.ORIGINAL -> rotated
            ImageFilterType.GRAYSCALE -> applyColorMatrix(rotated, ColorMatrix().apply { setSaturation(0f) })
            ImageFilterType.BW -> applyBlackAndWhite(rotated)
            ImageFilterType.ENHANCED -> applyColorEnhance(rotated)
        }

        outputFile.outputStream().use { out ->
            filtered.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }

        if (filtered != rotated) rotated.recycle()
        filtered.recycle()
        outputFile
    }

    private fun applyColorMatrix(src: Bitmap, matrix: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    /** Yüksek kontrastlı siyah-beyaz belge filtresi (gölge temizleme etkili) */
    private fun applyBlackAndWhite(src: Bitmap): Bitmap {
        val gray = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 2.4f
        val translate = (-0.5f * contrast + 0.5f) * 255f + 22f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        gray.postConcat(contrastMatrix)
        return applyColorMatrix(src, gray)
    }

    /** Renkli belge iyileştirme: canlı kontrast ve hafif aydınlatma */
    private fun applyColorEnhance(src: Bitmap): Bitmap {
        val contrast = 1.25f
        val brightness = 10f
        val translate = (-0.5f * contrast + 0.5f) * 255f + brightness
        val matrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return applyColorMatrix(src, matrix)
    }
}
