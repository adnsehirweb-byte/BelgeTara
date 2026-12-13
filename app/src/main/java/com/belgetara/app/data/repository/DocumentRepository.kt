package com.belgetara.app.data.repository

import android.content.Context
import android.net.Uri
import com.belgetara.app.data.local.DocumentDao
import com.belgetara.app.data.local.DocumentEntity
import com.belgetara.app.data.local.DocumentWithPages
import com.belgetara.app.data.local.ImageFilterType
import com.belgetara.app.data.local.PageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class DocumentRepository(
    private val context: Context,
    private val dao: DocumentDao
) {
    private val scansDir: File
        get() = File(context.filesDir, "scans").apply { mkdirs() }

    fun observeActive(): Flow<List<DocumentWithPages>> = dao.observeActiveDocuments()
    fun observeTrashed(): Flow<List<DocumentWithPages>> = dao.observeTrashedDocuments()
    fun observeById(docId: Long): Flow<DocumentWithPages?> = dao.observeDocumentWithPages(docId)

    suspend fun createDocumentFromUris(uris: List<Uri>, folderName: String = "Genel"): Long =
        withContext(Dispatchers.IO) {
            val timestamp = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
            val docId = dao.insertDocument(
                DocumentEntity(
                    title = "Belge $timestamp",
                    folderName = folderName
                )
            )
            val pages = uris.mapIndexedNotNull { idx, uri ->
                val savedFile = copyUriToInternal(uri) ?: return@mapIndexedNotNull null
                PageEntity(
                    documentId = docId,
                    orderIndex = idx,
                    originalPath = savedFile.absolutePath,
                    processedPath = savedFile.absolutePath
                )
            }
            if (pages.isNotEmpty()) {
                dao.insertPages(pages)
            }
            docId
        }

    suspend fun addPagesToDocument(docId: Long, uris: List<Uri>) = withContext(Dispatchers.IO) {
        val current = dao.getDocumentWithPages(docId) ?: return@withContext
        val startIndex = current.pages.size
        val newPages = uris.mapIndexedNotNull { i, uri ->
            val savedFile = copyUriToInternal(uri) ?: return@mapIndexedNotNull null
            PageEntity(
                documentId = docId,
                orderIndex = startIndex + i,
                originalPath = savedFile.absolutePath,
                processedPath = savedFile.absolutePath
            )
        }
        if (newPages.isNotEmpty()) {
            dao.insertPages(newPages)
            dao.updateDocument(current.document.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun updateDocument(doc: DocumentEntity) {
        dao.updateDocument(doc.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun moveToTrash(doc: DocumentEntity) {
        dao.updateDocument(doc.copy(isTrashed = true, updatedAt = System.currentTimeMillis()))
    }

    suspend fun restoreFromTrash(doc: DocumentEntity) {
        dao.updateDocument(doc.copy(isTrashed = false, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deletePermanently(docWithPages: DocumentWithPages) = withContext(Dispatchers.IO) {
        docWithPages.pages.forEach { page ->
            runCatching { File(page.originalPath).delete() }
            if (page.processedPath != page.originalPath) {
                runCatching { File(page.processedPath).delete() }
            }
        }
        dao.deleteDocument(docWithPages.document)
    }

    suspend fun updatePage(page: PageEntity) {
        dao.updatePage(page)
    }

    suspend fun swapPageOrder(pages: List<PageEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in pages.indices || toIndex !in pages.indices) return
        val mutable = pages.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        val reindexed = mutable.mapIndexed { idx, p -> p.copy(orderIndex = idx) }
        dao.updatePages(reindexed)
    }

    suspend fun deletePage(page: PageEntity) = withContext(Dispatchers.IO) {
        runCatching { File(page.originalPath).delete() }
        if (page.processedPath != page.originalPath) {
            runCatching { File(page.processedPath).delete() }
        }
        dao.deletePage(page)
    }

    fun newProcessedFile(): File = File(scansDir, "proc_${UUID.randomUUID()}.jpg")

    private fun copyUriToInternal(uri: Uri): File? {
        return runCatching {
            val dest = File(scansDir, "scan_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest
        }.getOrNull()
    }
}
