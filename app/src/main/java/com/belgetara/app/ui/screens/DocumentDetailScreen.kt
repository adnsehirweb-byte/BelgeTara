package com.belgetara.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.belgetara.app.data.local.ImageFilterType
import com.belgetara.app.engine.PdfQuality
import com.belgetara.app.ui.BelgeTaraViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DocumentDetailScreen(
    docId: Long,
    viewModel: BelgeTaraViewModel,
    onBack: () -> Unit,
    onAddPageFromGallery: () -> Unit
) {
    val context = LocalContext.current
    val docWithPages by viewModel.observeDocument(docId).collectAsState(initial = null)
    val isBusy by viewModel.isBusy.collectAsState()

    var title by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf("Genel") }
    var tags by remember { mutableStateOf("") }
    var selectedQuality by remember { mutableStateOf(PdfQuality.MEDIUM) }

    LaunchedEffect(docWithPages?.document?.id) {
        docWithPages?.document?.let {
            title = it.title
            folder = it.folderName
            tags = it.tagsCsv
        }
    }

    val current = docWithPages ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current.document.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = onAddPageFromGallery) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Sayfa Ekle")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Belge Bilgileri (İsim, Klasör, Etiket)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Belge Adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = folder,
                            onValueChange = { folder = it },
                            label = { Text("Klasör") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tags,
                            onValueChange = { tags = it },
                            label = { Text("Etiketler") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = { viewModel.updateMeta(current.document, title, folder, tags) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bilgileri Kaydet")
                    }
                }
            }

            // PDF Sıkıştırma & Dışa Aktarma / Paylaşma
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PDF Dışa Aktar ve Paylaş", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfQuality.entries.forEach { q ->
                            FilterChip(
                                selected = selectedQuality == q,
                                onClick = { selectedQuality = q },
                                label = { Text(q.labelTr) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.sharePdf(context, current, selectedQuality) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("PDF Paylaş")
                        }
                        OutlinedButton(
                            onClick = { viewModel.savePdfToDownloads(context, current, selectedQuality) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Dosyalara Kaydet")
                        }
                    }
                }
            }

            // Türkçe OCR (Cihaz Üzerinde)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Metin Tanıma (Türkçe OCR)", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = { viewModel.runOcr(current) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Metni Tara (İnternetsiz)")
                    }
                    if (current.document.extractedText.isNotBlank()) {
                        Text(current.document.extractedText, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.copyText(context, current.document.extractedText) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Kopyala")
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.exportTxtToDownloads(
                                        context,
                                        current.document.title,
                                        current.document.extractedText
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("TXT Kaydet")
                            }
                        }
                    }
                }
            }

            // Çoklu Sayfalar (Filtre, Döndürme, Sıralama, JPG Paylaş)
            Text("Sayfalar (${current.sortedPages.size})", style = MaterialTheme.typography.titleMedium)
            val pages = current.sortedPages
            pages.forEachIndexed { idx, page ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Sayfa ${idx + 1}", style = MaterialTheme.typography.titleSmall)
                            Row {
                                IconButton(
                                    onClick = { viewModel.movePage(pages, idx, idx - 1) },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Yukarı Taşı")
                                }
                                IconButton(
                                    onClick = { viewModel.movePage(pages, idx, idx + 1) },
                                    enabled = idx < pages.lastIndex
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Aşağı Taşı")
                                }
                                IconButton(onClick = { viewModel.rotatePage90(page) }) {
                                    Icon(Icons.Default.RotateRight, contentDescription = "Döndür")
                                }
                                IconButton(onClick = { viewModel.sharePageAsJpg(context, page) }) {
                                    Icon(Icons.Default.Share, contentDescription = "JPG Paylaş")
                                }
                                if (pages.size > 1) {
                                    IconButton(onClick = { viewModel.deletePage(page) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Sayfayı Sil")
                                    }
                                }
                            }
                        }

                        AsyncImage(
                            model = File(page.processedPath),
                            contentDescription = "Sayfa ${idx + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ImageFilterType.entries.forEach { filter ->
                                FilterChip(
                                    selected = page.filterType == filter,
                                    onClick = { viewModel.applyFilter(page, filter) },
                                    label = { Text(filter.labelTr) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
