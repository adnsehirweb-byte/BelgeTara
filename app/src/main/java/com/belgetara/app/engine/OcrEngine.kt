package com.belgetara.app.engine

import android.content.Context
import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Google ML Kit Text Recognition (Latin / Türkçe karakter destekli, tamamen cihaz üzerinde).
 */
object OcrEngine {

    suspend fun recognizePages(pagePaths: List<String>): String = withContext(Dispatchers.IO) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val builder = StringBuilder()
        try {
            pagePaths.forEachIndexed { idx, path ->
                val bmp = BitmapFactory.decodeFile(path) ?: return@forEachIndexed
                val image = InputImage.fromBitmap(bmp, 0)
                val result = recognizer.process(image).await()
                bmp.recycle()
                if (result.text.isNotBlank()) {
                    if (pagePaths.size > 1) {
                        builder.append("--- Sayfa ${idx + 1} ---\n")
                    }
                    builder.append(result.text.trim()).append("\n\n")
                }
            }
        } finally {
            recognizer.close()
        }
        builder.toString().trim()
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
