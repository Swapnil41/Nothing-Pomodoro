package com.nothing.nothingpomodoro

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.Configuration
import android.Manifest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import coil.ImageLoader
import coil.decode.SvgDecoder
import com.nothing.nothingpomodoro.notification.TimerNotificationPublisher
import com.nothing.nothingpomodoro.widget.PomodoroWidgetPublisher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    // Plain Activity-owned state, handed to Compose as getter/clear
    // callbacks — the same pattern already used for selectedIconUri below.
    // MainActivity never calls viewModel()/collectAsState()/remember() or
    // any @Composable function; NothingPomodoroApp owns FrontPageViewModel
    // and SettingsViewModel and does the actual backup work.
    private var selectedIconUri by mutableStateOf<Uri?>(null)
    private var audioResultCallback by mutableStateOf<((Uri?) -> Unit)?>(null)
    private var importedBackupUri by mutableStateOf<Uri?>(null)
    private var exportBackupUri by mutableStateOf<Uri?>(null)
    private var afterNotificationPermission by mutableStateOf<(() -> Unit)?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        TimerNotificationPublisher.markPermissionAsked(this)
        afterNotificationPermission?.invoke()
        afterNotificationPermission = null
    }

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
        Log.d("MainActivity", "Import launcher returned uri = $uri")
        if (uri != null) {
            importedBackupUri = uri
            Log.d("MainActivity", "importedBackupUri set to $uri")
        } else {
            Log.d("MainActivity", "Import launcher returned null (user cancelled)")
        }
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        Log.d("MainActivity", "Export launcher returned uri = $uri")
        if (uri != null) {
            exportBackupUri = uri
            Log.d("MainActivity", "exportBackupUri set to $uri")
        } else {
            Log.d("MainActivity", "Export launcher returned null (user cancelled)")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prepareWidgetConfigureIntent()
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
                onImportBackup = {
                    importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onExportBackup = {
                    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val fileName = "NothingPomodoro_Backup_$date.json"
                    exportBackupLauncher.launch(fileName)
                },
                getImportedBackupUri = { importedBackupUri },
                clearImportedBackupUri = { importedBackupUri = null },
                getExportBackupUri = { exportBackupUri },
                clearExportBackupUri = { exportBackupUri = null },
                onEnsureNotificationPermission = { then ->
                    if (TimerNotificationPublisher.needsPermissionPrompt(this)) {
                        TimerNotificationPublisher.markPermissionAsked(this)
                        afterNotificationPermission = then
                        if (Build.VERSION.SDK_INT >= 33) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            then()
                        }
                    } else {
                        then()
                    }
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        prepareWidgetConfigureIntent()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        LauncherIconSync.sync(this, newConfig)
    }

    /**
     * Widget add / "Widget settings" both launch [MainActivity] with
     * [AppWidgetManager.ACTION_APPWIDGET_CONFIGURE]. Bind the slot, confirm to the
     * launcher, then keep the app open so settings is useful.
     */
    private fun prepareWidgetConfigureIntent() {
        if (intent?.action != AppWidgetManager.ACTION_APPWIDGET_CONFIGURE) return

        setResult(RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        PomodoroWidgetPublisher.bindNewWidget(this, appWidgetId)
        setResult(
            RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )
    }
}
