package com.belgetara.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

data class OcrPageInput(
    val originalPath: String,
    val rotationDegrees: Int
)

/**
 * Google ML Kit Text Recognition (Latin / Türkçe karakter destekli, tamamen cihaz üzerinde).
 * Daha yüksek doğruluk için orijinal görseli döndürür, gerekirse büyütür,
 * yumuşak gri-kontrast ön işleme uygular ve metin bloklarını yukarıdan aşağıya sıralar.
 */
object OcrEngine {

    suspend fun recognizePages(pages: List<OcrPageInput>): String = withContext(Dispatchers.IO) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val builder = StringBuilder()
        try {
            pages.forEachIndexed { idx, page ->
                val prepared = prepareBitmapForOcr(page.originalPath, page.rotationDegrees)
                    ?: return@forEachIndexed
                val image = InputImage.fromBitmap(prepared, 0)
                val result = recognizer.process(image).await()
                prepared.recycle()

                // Blokları yukarıdan aşağıya, soldan sağa sırala
                val orderedText = result.textBlocks
                    .sortedWith(compareBy({ it.boundingBox?.top ?: 0 }, { it.boundingBox?.left ?: 0 }))
                    .joinToString("\n") { block ->
                        block.lines
                            .sortedBy { it.boundingBox?.top ?: 0 }
                            .joinToString("\n") { it.text.trim() }
                    }
                    .trim()

                if (orderedText.isNotBlank()) {
                    if (pages.size > 1) {
                        builder.append("--- Sayfa ${idx + 1} ---\n")
                    }
                    builder.append(orderedText).append("\n\n")
                }
            }
        } finally {
            recognizer.close()
        }
        builder.toString().trim()
    }

    private fun prepareBitmapForOcr(path: String, rotationDegrees: Int): Bitmap? {
        val raw = BitmapFactory.decodeFile(path) ?: return null

        // 1. Doğru açıya döndür
        val rotated = if (rotationDegrees % 360 != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it != raw) raw.recycle()
            }
        } else {
            raw
        }

        // 2. Küçük görselleri ML Kit'in küçük harfleri rahat okuması için en az 1600 px genişliğe çıkar
        val scaled = if (rotated.width < 1600) {
            val scale = 1600f / rotated.width.toFloat()
            val targetH = (rotated.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rotated, 1600, targetH, true).also {
                if (it != rotated) rotated.recycle()
            }
        } else {
            rotated
        }

        // 3. Yumuşak gri tonlama + hafif kontrast (Türkçe harf noktalarını bozmadan arka planı temizler)
        val out = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val gray = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.35f
        val translate = (-0.5f * contrast + 0.5f) * 255f + 12f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        gray.postConcat(contrastMatrix)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(gray) }
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        scaled.recycle()

        return out
    }

    suspend fun writeTextFile(context: Context, title: String, text: String): File =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = title.replace(Regex("[^a-zA-Z0-9ğüşıöçĞÜŞİÖÇ _-]"), "_").ifBlank { "Metin" }
            val file = File(exportDir, "${safeName}.txt")
            file.writeText(text, Charsets.UTF_8)
            file
        }
}
