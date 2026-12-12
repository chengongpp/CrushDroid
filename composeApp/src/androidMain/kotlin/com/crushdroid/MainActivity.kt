package com.crushdroid

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.crushdroid.platform.AndroidPlatformBridge
import com.crushdroid.platform.PickedFile
import com.crushdroid.ui.CrushApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingPickCallback: ((List<PickedFile>) -> Unit)? = null

    private val openDocumentsLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
            val cb = pendingPickCallback
            pendingPickCallback = null
            if (cb == null || uris.isEmpty()) return@registerForActivityResult
            CoroutineScope(Dispatchers.IO).launch {
                val files = uris.mapNotNull { uri -> readPickedFile(uri) }
                runOnUiThread { cb(files) }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        AndroidPlatformBridge.init(
            context = applicationContext,
            filePickerLauncher = { callback ->
                pendingPickCallback = callback
                runOnUiThread {
                    openDocumentsLauncher.launch(arrayOf("*/*"))
                }
            },
        )

        setContent {
            CrushApp()
        }
    }

    private fun readPickedFile(uri: Uri): PickedFile? = runCatching {
        val resolver = contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        var name = "attachment"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = cursor.getString(idx) ?: name
            }
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        PickedFile(
            fileName = name,
            filePath = uri.toString(),
            mimeType = mime,
            bytes = bytes,
        )
    }.getOrNull()
}
