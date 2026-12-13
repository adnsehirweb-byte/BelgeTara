package com.belgetara.app

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.belgetara.app.ui.BelgeTaraViewModel
import com.belgetara.app.ui.screens.DocumentDetailScreen
import com.belgetara.app.ui.screens.HomeScreen
import com.belgetara.app.ui.theme.BelgeTaraTheme
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

class MainActivity : ComponentActivity() {

    private val viewModel: BelgeTaraViewModel by viewModels()

    private var activeDocIdForGalleryAdd: Long? = null
    private var openDocCallback: ((Long) -> Unit)? = null

    private val scannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val uris = scanResult?.pages?.map { it.imageUri }.orEmpty()
            if (uris.isNotEmpty()) {
                viewModel.createFromUris(uris) { newId ->
                    openDocCallback?.invoke(newId)
                }
            }
        }
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult
        val targetDocId = activeDocIdForGalleryAdd
        if (targetDocId != null) {
            viewModel.addPages(targetDocId, uris)
            activeDocIdForGalleryAdd = null
        } else {
            viewModel.createFromUris(uris) { newId ->
                openDocCallback?.invoke(newId)
            }
        }
    }

    private fun startDocumentScanner() {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(30)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(this)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener {
                Toast.makeText(this, "Tarayıcı başlatılamadı: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
            }
    }

    private fun openGallery(targetDocId: Long? = null) {
        activeDocIdForGalleryAdd = targetDocId
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val isDark by viewModel.isDarkTheme.collectAsState()
            var selectedDocId by remember { mutableStateOf<Long?>(null) }
            openDocCallback = { id -> selectedDocId = id }

            BelgeTaraTheme(darkTheme = isDark) {
                val docId = selectedDocId
                if (docId == null) {
                    HomeScreen(
                        viewModel = viewModel,
                        onScanClick = { startDocumentScanner() },
                        onGalleryClick = { openGallery(null) },
                        onOpenDocument = { selectedDocId = it }
                    )
                } else {
                    DocumentDetailScreen(
                        docId = docId,
                        viewModel = viewModel,
                        onBack = { selectedDocId = null },
                        onAddPageFromGallery = { openGallery(docId) }
                    )
                }
            }
        }
    }
}
