package com.belgetara.app.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.belgetara.app.BelgeTaraApp
import com.belgetara.app.data.local.DocumentEntity
import com.belgetara.app.data.local.DocumentWithPages
import com.belgetara.app.data.local.ImageFilterType
import com.belgetara.app.data.local.PageEntity
import com.belgetara.app.engine.ImageProcessor
import com.belgetara.app.engine.OcrEngine
import com.belgetara.app.engine.OcrPageInput
import com.belgetara.app.engine.PdfEngine
import com.belgetara.app.engine.PdfQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class SortOrder { DATE_DESC, NAME_ASC }

class BelgeTaraViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as BelgeTaraApp).repository

    val activeDocuments: StateFlow<List<DocumentWithPages>> = repo.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedDocuments: StateFlow<List<DocumentWithPages>> = repo.observeTrashed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isDarkTheme = MutableStateFlow(false)
    val isBusy = MutableStateFlow(false)

    fun observeDocument(docId: Long): Flow<DocumentWithPages?> = repo.observeById(docId)

    fun toggleTheme() {
        isDarkTheme.value = !isDarkTheme.value
    }

    fun createFromUris(uris: List<Uri>, onCreated: (Long) -> Unit) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isBusy.value = true
            val id = repo.createDocumentFromUris(uris)
            isBusy.value = false
            onCreated(id)
        }
    }

    fun addPages(docId: Long, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isBusy.value = true
            repo.addPagesToDocument(docId, uris)
            isBusy.value = false
        }
    }

    fun updateMeta(doc: DocumentEntity, title: String, folder: String, tagsCsv: String) {
        viewModelScope.launch {
            repo.updateDocument(doc.copy(title = title.ifBlank { doc.title }, folderName = folder.ifBlank { "Genel" }, tagsCsv = tagsCsv))
        }
    }

    fun toggleFavorite(doc: DocumentEntity) {
        viewModelScope.launch {
            repo.updateDocument(doc.copy(isFavorite = !doc.isFavorite))
        }
    }

    fun moveToTrash(doc: DocumentEntity) {
        viewModelScope.launch { repo.moveToTrash(doc) }
    }

    fun restoreFromTrash(doc: DocumentEntity) {
        viewModelScope.launch { repo.restoreFromTrash(doc) }
    }

    fun deletePermanently(docWithPages: DocumentWithPages) {
        viewModelScope.launch { repo.deletePermanently(docWithPages) }
    }

    fun applyFilter(page: PageEntity, filter: ImageFilterType) {
        viewModelScope.launch {
            isBusy.value = true
            runCatching {
                val out = repo.newProcessedFile()
                ImageProcessor.processPage(page.originalPath, out, filter, page.rotationDegrees)
                repo.updatePage(page.copy(filterType = filter, processedPath = out.absolutePath))
            }
            isBusy.value = false
        }
    }

    fun rotatePage90(page: PageEntity) {
        viewModelScope.launch {
            isBusy.value = true
            val nextRot = (page.rotationDegrees + 90) % 360
            runCatching {
                val out = repo.newProcessedFile()
                ImageProcessor.processPage(page.originalPath, out, page.filterType, nextRot)
                repo.updatePage(page.copy(rotationDegrees = nextRot, processedPath = out.absolutePath))
            }
            isBusy.value = false
        }
    }

    fun movePage(pages: List<PageEntity>, fromIdx: Int, toIdx: Int) {
        viewModelScope.launch { repo.swapPageOrder(pages, fromIdx, toIdx) }
    }

    fun deletePage(page: PageEntity) {
        viewModelScope.launch { repo.deletePage(page) }
    }

    fun runOcr(docWithPages: DocumentWithPages) {
        viewModelScope.launch {
            isBusy.value = true
            val inputs = docWithPages.sortedPages.map {
                OcrPageInput(originalPath = it.originalPath, rotationDegrees = it.rotationDegrees)
            }
            val text = runCatching { OcrEngine.recognizePages(inputs) }.getOrDefault("")
            repo.updateDocument(docWithPages.document.copy(extractedText = text))
            isBusy.value = false
            toast(if (text.isBlank()) "Metin bulunamadı" else "Türkçe OCR tamamlandı")
        }
    }

    fun copyText(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("BelgeTara Metin", text))
        toast("Metin panoya kopyalandı")
    }

    fun exportTxtToDownloads(context: Context, title: String, text: String) {
        viewModelScope.launch {
            val file = OcrEngine.writeTextFile(context, title, text)
            val ok = PdfEngine.saveToDownloads(context, file, file.name, "text/plain")
            toast(if (ok) "İndirilenler/BelgeTara klasörüne kaydedildi" else "Kaydetme başarısız")
        }
    }

    fun sharePdf(context: Context, docWithPages: DocumentWithPages, quality: PdfQuality) {
        viewModelScope.launch {
            isBusy.value = true
            val paths = docWithPages.sortedPages.map { it.processedPath }
            runCatching {
                val pdf = PdfEngine.createPdf(context, docWithPages.document.title, paths, quality)
                PdfEngine.shareFile(context, pdf, "application/pdf", "PDF Paylaş")
            }.onFailure { toast("PDF oluşturulamadı") }
            isBusy.value = false
        }
    }

    fun savePdfToDownloads(context: Context, docWithPages: DocumentWithPages, quality: PdfQuality) {
        viewModelScope.launch {
            isBusy.value = true
            val paths = docWithPages.sortedPages.map { it.processedPath }
            val ok = runCatching {
                val pdf = PdfEngine.createPdf(context, docWithPages.document.title, paths, quality)
                PdfEngine.saveToDownloads(context, pdf, pdf.name, "application/pdf")
            }.getOrDefault(false)
            isBusy.value = false
            toast(if (ok) "PDF Dosyalar (İndirilenler/BelgeTara) klasörüne kaydedildi" else "Kaydetme başarısız")
        }
    }

    fun sharePageAsJpg(context: Context, page: PageEntity) {
        val file = File(page.processedPath)
        if (file.exists()) {
            PdfEngine.shareFile(context, file, "image/jpeg", "JPG Paylaş")
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
    }
}
