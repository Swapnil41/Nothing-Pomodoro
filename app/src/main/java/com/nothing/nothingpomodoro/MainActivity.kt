package com.nothing.nothingpomodoro

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import coil.ImageLoader
import coil.decode.SvgDecoder

class MainActivity : ComponentActivity() {
    private var selectedIconUri by mutableStateOf<Uri?>(null)
    private var audioResultCallback by mutableStateOf<((Uri?) -> Unit)?>(null)
    private var importResultCallback by mutableStateOf<((Uri?) -> Unit)?>(null)

    private val pickSvgLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        selectedIconUri = uri
    }

    private val pickAudioLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        audioResultCallback?.invoke(uri)
        audioResultCallback = null
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        importResultCallback?.invoke(uri)
        importResultCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val imageLoader = ImageLoader.Builder(this)
            .components {
                add(SvgDecoder.Factory())
            }
            .build()

        setContent {
            NothingPomodoroApp(
                onPickIcon = { pickSvgLauncher.launch(arrayOf("image/svg+xml")) },
                getSelectedIconUri = { selectedIconUri },
                clearSelectedIconUri = { selectedIconUri = null },
                imageLoader = imageLoader,
                onPickWorkAudio = { callback ->
                    audioResultCallback = callback
                    pickAudioLauncher.launch("audio/*")
                },
                onPickBreakAudio = { callback ->
                    audioResultCallback = callback
                    pickAudioLauncher.launch("audio/*")
                },
                onImportBackup = { callback ->
                    importResultCallback = callback
                    importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                }
            )
        }
    }
}
