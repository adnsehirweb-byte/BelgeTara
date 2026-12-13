package com.belgetara.app.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

enum class PdfQuality(val labelTr: String, val maxWidthPx: Int, val jpegQuality: Int) {
    HIGH("Yüksek Kalite", 1654, 90),      // ~200 DPI A4
    MEDIUM("Orta (Dengeli)", 1240, 75),   // ~150 DPI A4
    LOW("Sıkıştırılmış (Küçük)", 850, 55) // E-posta / başvuru yüklemeleri için
}

object PdfEngine {

    /**
     * Android'in yerleşik PdfDocument sınıfıyla çoklu sayfa PDF üretir.
     * Sıkıştırma seviyesi seçilebilir (Yüksek / Orta / Sıkıştırılmış).
     */
    suspend fun createPdf(
        context: Context,
        title: String,
        pagePaths: List<String>,
        quality: PdfQuality = PdfQuality.MEDIUM
    ): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = title.replace(Regex("[^a-zA-Z0-9ğüşıöçĞÜŞİÖÇ _-]"), "_").ifBlank { "Belge" }
        val outFile = File(exportDir, "${safeName}.pdf")

        val pdf = PdfDocument()
        try {
            pagePaths.forEachIndexed { index, path ->
                val scaled = decodeAndCompress(path, quality) ?: return@forEachIndexed
                val pageInfo = PdfDocument.PageInfo.Builder(scaled.width, scaled.height, index + 1).create()
                val page = pdf.startPage(pageInfo)
                page.canvas.drawBitmap(scaled, null, Rect(0, 0, scaled.width, scaled.height), null)
                pdf.finishPage(page)
                scaled.recycle()
            }
            outFile.outputStream().use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
        outFile
    }

    /**
     * PDF, JPG veya TXT dosyasını telefondaki İndirilenler (Dosyalar) klasörüne kaydeder.
     */
    suspend fun saveToDownloads(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BelgeTara")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { it.copyTo(out) }
                }
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "BelgeTara"
                ).apply { mkdirs() }
                val dest = File(dir, displayName)
                sourceFile.copyTo(dest, overwrite = true)
                true
            }
        }.getOrDefault(false)
    }

    /**
     * WhatsApp, Telegram, E-posta vb. uygulamalara doğrudan dosya paylaşımı açar.
     */
    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String = "Belgeyi Paylaş") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun decodeAndCompress(path: String, quality: PdfQuality): Bitmap? {
        val raw = BitmapFactory.decodeFile(path) ?: return null
        val resized = if (raw.width > quality.maxWidthPx) {
            val ratio = quality.maxWidthPx.toFloat() / raw.width.toFloat()
            val newH = (raw.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, quality.maxWidthPx, newH, true).also {
                if (it != raw) raw.recycle()
            }
        } else {
            raw
        }

        val baos = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, baos)
        resized.recycle()
        val bytes = baos.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
}
