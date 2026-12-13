package com.belgetara.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.belgetara.app.R
import com.belgetara.app.data.local.DocumentWithPages
import com.belgetara.app.ui.BelgeTaraViewModel
import com.belgetara.app.ui.SortOrder
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: BelgeTaraViewModel,
    onScanClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onOpenDocument: (Long) -> Unit
) {
    val activeDocs by viewModel.activeDocuments.collectAsState()
    val trashedDocs by viewModel.trashedDocuments.collectAsState()
    val isDark by viewModel.isDarkTheme.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Tümü, 1: Favoriler, 2: Çöp
    var sortOrder by remember { mutableStateOf(SortOrder.DATE_DESC) }

    val displayed = remember(activeDocs, trashedDocs, searchQuery, selectedTab, sortOrder) {
        val base = when (selectedTab) {
            1 -> activeDocs.filter { it.document.isFavorite }
            2 -> trashedDocs
            else -> activeDocs
        }
        val filtered = if (searchQuery.isBlank()) base else {
            val q = searchQuery.lowercase()
            base.filter {
                it.document.title.lowercase().contains(q) ||
                    it.document.folderName.lowercase().contains(q) ||
                    it.document.tagsCsv.lowercase().contains(q) ||
                    it.document.extractedText.lowercase().contains(q)
            }
        }
        when (sortOrder) {
            SortOrder.DATE_DESC -> filtered.sortedByDescending { it.document.updatedAt }
            SortOrder.NAME_ASC -> filtered.sortedBy { it.document.title.lowercase() }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = {
                        sortOrder = if (sortOrder == SortOrder.DATE_DESC) SortOrder.NAME_ASC else SortOrder.DATE_DESC
                    }) {
                        Icon(Icons.Default.Sort, contentDescription = "Sırala")
                    }
                    IconButton(onClick = { viewModel.toggleTheme() }) {
                        Icon(
                            if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Tema"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab != 2) {
                ExtendedFloatingActionButton(
                    onClick = onScanClick,
                    icon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                    text = { Text(stringResource(R.string.scan_camera)) }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text(stringResource(R.string.tab_all)) }
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text(stringResource(R.string.tab_favorites)) }
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("${stringResource(R.string.tab_trash)} (${trashedDocs.size})") }
                )
            }

            if (selectedTab != 2) {
                OutlinedButton(
                    onClick = onGalleryClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.import_gallery))
                }
            }

            if (displayed.isEmpty()) {
                Text(
                    text = if (selectedTab == 2) stringResource(R.string.empty_trash)
                    else stringResource(R.string.empty_docs),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 24.dp)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(displayed, key = { it.document.id }) { item ->
                        DocumentCard(
                            item = item,
                            isTrash = selectedTab == 2,
                            onClick = { if (selectedTab != 2) onOpenDocument(item.document.id) },
                            onToggleFav = { viewModel.toggleFavorite(item.document) },
                            onTrash = { viewModel.moveToTrash(item.document) },
                            onRestore = { viewModel.restoreFromTrash(item.document) },
                            onDeleteForever = { viewModel.deletePermanently(item) }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
private fun DocumentCard(
    item: DocumentWithPages,
    isTrash: Boolean,
    onClick: () -> Unit,
    onToggleFav: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val coverPath = item.sortedPages.firstOrNull()?.processedPath
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (coverPath != null) {
                AsyncImage(
                    model = File(coverPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(item.document.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${item.document.folderName} • ${item.pages.size} sayfa",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.document.tagsCsv.isNotBlank()) {
                    Text(
                        text = "#${item.document.tagsCsv}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (isTrash) {
                IconButton(onClick = onRestore) {
                    Icon(Icons.Default.RestoreFromTrash, contentDescription = "Geri Yükle")
                }
                IconButton(onClick = onDeleteForever) {
                    Icon(Icons.Default.DeleteForever, contentDescription = "Kalıcı Sil")
                }
            } else {
                IconButton(onClick = onToggleFav) {
                    Icon(
                        if (item.document.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Favori"
                    )
                }
                IconButton(onClick = onTrash) {
                    Icon(Icons.Default.Delete, contentDescription = "Çöp Kutusuna Taşı")
                }
            }
        }
    }
}
