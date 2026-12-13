package com.belgetara.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.belgetara.app.data.local.DocumentWithPages
import com.belgetara.app.ui.BelgeTaraViewModel
import com.belgetara.app.ui.SortOrder
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    // 0: Ana Sayfa, 1: Belgeler, 2: Favoriler, 3: Ayarlar, 4: Çöp Kutusu
    var navTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf(SortOrder.DATE_DESC) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = when (navTab) {
                            0 -> "BelgeTara"
                            1 -> "Belgelerim"
                            2 -> "Favorilerim"
                            4 -> "Çöp Kutusu"
                            else -> "Ayarlar"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (navTab == 1 || navTab == 2) {
                        IconButton(onClick = {
                            sortOrder = if (sortOrder == SortOrder.DATE_DESC) SortOrder.NAME_ASC else SortOrder.DATE_DESC
                        }) {
                            Icon(Icons.Default.Sort, contentDescription = "Sırala")
                        }
                    }
                    if (navTab != 4) {
                        IconButton(onClick = { navTab = 4 }) {
                            Icon(Icons.Default.Delete, contentDescription = "Çöp Kutusu")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (navTab == 1 || navTab == 2) {
                FloatingActionButton(
                    onClick = onScanClick,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tara")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = navTab == 0,
                    onClick = { navTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("Ana Sayfa") }
                )
                NavigationBarItem(
                    selected = navTab == 1,
                    onClick = { navTab = 1 },
                    icon = { Icon(Icons.Default.Description, contentDescription = null) },
                    label = { Text("Belgeler") }
                )
                NavigationBarItem(
                    selected = navTab == 2,
                    onClick = { navTab = 2 },
                    icon = { Icon(Icons.Default.Star, contentDescription = null) },
                    label = { Text("Favoriler") }
                )
                NavigationBarItem(
                    selected = navTab == 3,
                    onClick = { navTab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("Ayarlar") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (navTab) {
                0 -> DashboardTab(
                    activeDocs = activeDocs,
                    trashedCount = trashedDocs.size,
                    onScanClick = onScanClick,
                    onGalleryClick = onGalleryClick,
                    onOpenDocs = { navTab = 1 },
                    onOpenTrash = { navTab = 4 },
                    onOpenDocument = onOpenDocument
                )

                1, 2, 4 -> DocumentsListTab(
                    docs = when (navTab) {
                        2 -> activeDocs.filter { it.document.isFavorite }
                        4 -> trashedDocs
                        else -> activeDocs
                    },
                    isTrash = navTab == 4,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    sortOrder = sortOrder,
                    onOpenDocument = onOpenDocument,
                    onToggleFav = { viewModel.toggleFavorite(it.document) },
                    onTrash = { viewModel.moveToTrash(it.document) },
                    onRestore = { viewModel.restoreFromTrash(it.document) },
                    onDeleteForever = { viewModel.deletePermanently(it) }
                )

                3 -> SettingsTab(
                    isDark = isDark,
                    onToggleDark = { viewModel.toggleTheme() },
                    sortOrder = sortOrder,
                    onToggleSort = {
                        sortOrder = if (sortOrder == SortOrder.DATE_DESC) SortOrder.NAME_ASC else SortOrder.DATE_DESC
                    },
                    onOpenTrash = { navTab = 4 }
                )
            }
        }
    }
}

@Composable
private fun DashboardTab(
    activeDocs: List<DocumentWithPages>,
    trashedCount: Int,
    onScanClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onOpenDocs: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDocument: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Büyük mavi "Tarama Yap (Kamera)" kartı
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF2563EB), Color(0xFF3B82F6))
                    )
                )
                .clickable(onClick = onScanClick),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tarama Yap",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "(Kamera)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        // Galeriden Seç & Dosyalarım
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickTile(
                title = "Galeriden Seç",
                icon = Icons.Default.PhotoLibrary,
                tint = Color(0xFF2563EB),
                modifier = Modifier.weight(1f),
                onClick = onGalleryClick
            )
            QuickTile(
                title = "Dosyalarım (${activeDocs.size})",
                icon = Icons.Default.Folder,
                tint = Color(0xFF0EA5E9),
                modifier = Modifier.weight(1f),
                onClick = onOpenDocs
            )
        }

        Text(
            text = "Hızlı İşlemler",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickTile(
                title = "OCR\n(Metin Tanıma)",
                icon = Icons.Default.DocumentScanner,
                tint = Color(0xFF10B981),
                modifier = Modifier.weight(1f),
                onClick = {
                    activeDocs.firstOrNull()?.let { onOpenDocument(it.document.id) } ?: onScanClick()
                }
            )
            QuickTile(
                title = "PDF Oluştur",
                icon = Icons.Default.PictureAsPdf,
                tint = Color(0xFFEF4444),
                modifier = Modifier.weight(1f),
                onClick = {
                    activeDocs.firstOrNull()?.let { onOpenDocument(it.document.id) } ?: onScanClick()
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickTile(
                title = "Çöp Kutusu ($trashedCount)",
                icon = Icons.Default.Delete,
                tint = Color(0xFF8B5CF6),
                modifier = Modifier.weight(1f),
                onClick = onOpenTrash
            )
            QuickTile(
                title = "Tüm Belgeler",
                icon = Icons.Default.Description,
                tint = Color(0xFFF59E0B),
                modifier = Modifier.weight(1f),
                onClick = onOpenDocs
            )
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(104.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun DocumentsListTab(
    docs: List<DocumentWithPages>,
    isTrash: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    sortOrder: SortOrder,
    onOpenDocument: (Long) -> Unit,
    onToggleFav: (DocumentWithPages) -> Unit,
    onTrash: (DocumentWithPages) -> Unit,
    onRestore: (DocumentWithPages) -> Unit,
    onDeleteForever: (DocumentWithPages) -> Unit
) {
    val displayed = remember(docs, searchQuery, sortOrder) {
        val filtered = if (searchQuery.isBlank()) docs else {
            val q = searchQuery.lowercase()
            docs.filter {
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

    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!isTrash) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Belge, klasör veya metin ara…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (displayed.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (isTrash) "Çöp kutusu boş." else "Henüz belge yok.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(displayed, key = { it.document.id }) { item ->
                    val coverPath = item.sortedPages.firstOrNull()?.processedPath
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!isTrash) onOpenDocument(item.document.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.document.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${item.pages.size} sayfa • ${dateFmt.format(Date(item.document.updatedAt))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isTrash) {
                                IconButton(onClick = { onRestore(item) }) {
                                    Icon(Icons.Default.RestoreFromTrash, contentDescription = "Geri Yükle")
                                }
                                IconButton(onClick = { onDeleteForever(item) }) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Kalıcı Sil", tint = Color(0xFFEF4444))
                                }
                            } else {
                                IconButton(onClick = { onToggleFav(item) }) {
                                    Icon(
                                        imageVector = if (item.document.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Favori",
                                        tint = if (item.document.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onTrash(item) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Sil")
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    isDark: Boolean,
    onToggleDark: () -> Unit,
    sortOrder: SortOrder,
    onToggleSort: () -> Unit,
    onOpenTrash: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Genel Ayarlar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text("Karanlık Tema")
                    }
                    Switch(checked = isDark, onCheckedChange = { onToggleDark() })
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleSort),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sıralama Kriteri")
                    Text(
                        text = if (sortOrder == SortOrder.DATE_DESC) "Tarihe Göre" else "İsme Göre",
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenTrash),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Çöp Kutusu")
                    Text("Aç", color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Text("Diğer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("BelgeTara v1.0", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Reklamsız, filigransız, tamamen cihaz üzerinde çalışan belge tarayıcı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
