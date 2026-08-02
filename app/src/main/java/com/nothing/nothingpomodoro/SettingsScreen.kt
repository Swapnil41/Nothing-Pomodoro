package com.nothing.nothingpomodoro

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nothing.nothingpomodoro.model.BackupData
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.DotMatrixFontFamily
import com.nothing.nothingpomodoro.ui.theme.NType82FontFamily
import com.nothing.nothingpomodoro.ui.theme.PaperWhite
import com.nothing.nothingpomodoro.ui.theme.SettingsCardGrey
import com.nothing.nothingpomodoro.ui.theme.SettingsDividerGrey
import com.nothing.nothingpomodoro.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    viewModel: com.nothing.nothingpomodoro.ui.viewmodel.SettingsViewModel,
    onBack: () -> Unit = {},
    onPickWorkAudio: (onResult: (Uri?) -> Unit) -> Unit = {},
    onPickBreakAudio: (onResult: (Uri?) -> Unit) -> Unit = {},
    onImportBackup: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    frontPageViewModel: com.nothing.nothingpomodoro.viewmodel.FrontPageViewModel? = null
) {
    Log.d("SettingsScreen", "SettingsViewModel instance: ${viewModel.hashCode()}")
    val settings by viewModel.settings.collectAsState()
    val showRestoreDialog by viewModel.showRestoreDialog.collectAsState()
    
    // Log when showRestoreDialog changes
    androidx.compose.runtime.LaunchedEffect(showRestoreDialog) {
        Log.d("SettingsScreen", "Observed showRestoreDialog = $showRestoreDialog")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp)
    ) {
        Spacer(modifier = Modifier.height(150.dp))

        // Page Heading
        Text(
            text = "Settings",
            fontFamily = DotMatrixFontFamily,
            fontSize = 40.sp,
            color = PaperWhite,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(40.dp))

        // SECTION 2 — TIMER
        SectionLabel(text = "Timer")
        Spacer(modifier = Modifier.height(10.dp))

        // Timer Settings Rows
        SettingRow(
            label = "Auto Start Session",
            checked = settings.autoStartSession,
            onCheckedChange = { viewModel.setAutoStartSession(it) },
            isFirst = true,
            isLast = false
        )
        Spacer(modifier = Modifier.height(3.dp))
        SettingRow(
            label = "Skip Break",
            checked = settings.skipBreak,
            onCheckedChange = { viewModel.setSkipBreak(it) },
            isFirst = false,
            isLast = true
        )

        Spacer(modifier = Modifier.height(28.dp))

        // SECTION 3 — DISPLAY
        SectionLabel(text = "Display")
        Spacer(modifier = Modifier.height(10.dp))

        // Display Settings Rows
        // Always On Display - Single expandable card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(
                    RoundedCornerShape(
                        topStart = 19.dp,
                        topEnd = 19.dp,
                        bottomStart = 4.dp,
                        bottomEnd = 4.dp
                    )
                )
                .background(SettingsCardGrey)
        ) {
            // Toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 16.dp, vertical = 0.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Always On Display",
                    fontFamily = NType82FontFamily,
                    fontSize = 20.sp,
                    color = if (settings.keepScreenAwake) PaperWhite else PaperWhite.copy(alpha = 0.4f),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.alwaysOnDisplay,
                    onCheckedChange = { if (settings.keepScreenAwake) viewModel.setAlwaysOnDisplay(it) },
                    enabled = settings.keepScreenAwake,
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedTrackColor = Color.White,
                        checkedThumbColor = Color(0xFF000000)
                    )
                )
            }
            
            // Warning text
            if (!settings.keepScreenAwake) {
                Spacer(modifier = Modifier.height(0.dp))
                Text(
                    text = "*Requires \"Keep The Screen On\" to be enabled.",
                    fontFamily = NType82FontFamily,
                    fontSize = 14.sp,
                    color = PaperWhite.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        SettingRow(
            label = "Keep The Screen On",
            checked = settings.keepScreenAwake,
            onCheckedChange = { 
                viewModel.setKeepScreenAwake(it)
                if (!it) viewModel.setAlwaysOnDisplay(false)
            },
            isFirst = false,
            isLast = true
        )

        Spacer(modifier = Modifier.height(28.dp))

        // SECTION 4 — SOUND
        SectionLabel(text = "Sound")
        Spacer(modifier = Modifier.height(10.dp))

        // Sound Settings Rows
        SettingRow(
            label = "Timer Ticking",
            checked = settings.timerTicking,
            onCheckedChange = { viewModel.setTimerTicking(it) },
            isFirst = true,
            isLast = false
        )
        Spacer(modifier = Modifier.height(3.dp))
        SettingRow(
            label = "Timer Start Reminder",
            checked = settings.beepSound,
            onCheckedChange = { viewModel.setBeepSound(it) },
            isFirst = false,
            isLast = false
        )
        Spacer(modifier = Modifier.height(3.dp))
        SettingRow(
            label = "Timer End Reminder",
            checked = settings.timerEndReminder,
            onCheckedChange = { viewModel.setTimerEndReminder(it) },
            isFirst = false,
            isLast = false
        )
        Spacer(modifier = Modifier.height(3.dp))
        SettingRow(
            label = "Haptic Feedback",
            checked = settings.hapticFeedback,
            onCheckedChange = { viewModel.setHapticFeedback(it) },
            isFirst = false,
            isLast = false
        )
        Spacer(modifier = Modifier.height(3.dp))
        
        // Background Music - Single expandable card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(
                    RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 4.dp,
                        bottomStart = 19.dp,
                        bottomEnd = 19.dp
                    )
                )
                .background(SettingsCardGrey)
        ) {
            // Toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 16.dp, vertical = 0.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Background Music",
                    fontFamily = NType82FontFamily,
                    fontSize = 20.sp,
                    color = PaperWhite,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.backgroundMusic,
                    onCheckedChange = { viewModel.setBackgroundMusic(it) },
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedTrackColor = Color.White,
                        checkedThumbColor = Color(0xFF000000)
                    )
                )
            }
            
            // Expanded content
            if (settings.backgroundMusic) {
                Spacer(modifier = Modifier.height(0.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .padding(horizontal = 32.dp, vertical = 0.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        val filename = settings.audioFilename
                        Text(
                            text = if (filename != null) 
                                filename.take(25).let { if (filename.length > 25) "$it..." else it }
                            else "Add Audio",
                            fontFamily = NType82FontFamily,
                            fontSize = 16.sp,
                            color = PaperWhite.copy(alpha = if (filename != null) 1.0f else 0.6f),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(33.dp)
                            .clip(CircleShape)
                            .border(3.dp, PaperWhite, CircleShape)
                            .clickable { onPickWorkAudio { uri -> uri?.let { viewModel.setWorkAudioUriWithFilenameExtraction(it) } } },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Work Audio",
                            tint = PaperWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // SECTION 5 — DATA STORE
        SectionLabel(text = "Data Store")
        Spacer(modifier = Modifier.height(10.dp))

        // Data Store Rows
        ActionRow(
            label = "Backup Data",
            onClick = { onExportBackup() },
            isFirst = true,
            isLast = false
        )
        Spacer(modifier = Modifier.height(3.dp))
        ActionRow(
            label = "Import Data",
            onClick = { onImportBackup() },
            isFirst = false,
            isLast = true
        )

        Spacer(modifier = Modifier.height(40.dp))
    }

    // Restore Confirmation Dialog
    if (showRestoreDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.dismissRestoreDialog() },
            title = {
                Text(
                    text = "Restore Backup",
                    fontFamily = NType82FontFamily,
                    color = PaperWhite
                )
            },
            text = {
                Text(
                    text = "This will replace your current app data with the selected backup.\n\nYour current tasks, settings, statistics and session history will be replaced.\n\nThis action cannot be undone.",
                    fontFamily = NType82FontFamily,
                    color = PaperWhite.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        frontPageViewModel?.let { viewModel.restoreBackup(it) }
                    }
                ) {
                    Text(
                        text = "Restore",
                        fontFamily = NType82FontFamily,
                        color = PaperWhite
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissRestoreDialog() }
                ) {
                    Text(
                        text = "Cancel",
                        fontFamily = NType82FontFamily,
                        color = PaperWhite.copy(alpha = 0.6f)
                    )
                }
            },
            containerColor = SettingsCardGrey
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = NType82FontFamily,
        fontSize = 14.sp,
        color = PaperWhite.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun SettingsCard(
    cornerRadius: androidx.compose.ui.unit.Dp,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(SettingsCardGrey)
    ) {
        content()
    }
}

@Composable
fun SettingRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isFirst: Boolean,
    isLast: Boolean,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(
                RoundedCornerShape(
                    topStart = if (isFirst) 19.dp else 4.dp,
                    topEnd = if (isFirst) 19.dp else 4.dp,
                    bottomStart = if (isLast) 19.dp else 4.dp,
                    bottomEnd = if (isLast) 19.dp else 4.dp
                )
            )
            .background(SettingsCardGrey)
            .padding(horizontal = 16.dp, vertical = 0.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = NType82FontFamily,
            fontSize = 20.sp,
            color = if (enabled) PaperWhite else PaperWhite.copy(alpha = 0.4f),
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedTrackColor = Color.White,
                checkedThumbColor = Color(0xFF000000)
            )
        )
    }
}

@Composable
fun MusicPickerRow(
    label: String,
    workAudioUri: String?,
    breakAudioUri: String?,
    onPickWorkAudio: () -> Unit,
    onPickBreakAudio: () -> Unit,
    isFirst: Boolean,
    isLast: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(
                RoundedCornerShape(
                    topStart = if (isFirst) 19.dp else 4.dp,
                    topEnd = if (isFirst) 19.dp else 4.dp,
                    bottomStart = if (isLast) 19.dp else 4.dp,
                    bottomEnd = if (isLast) 19.dp else 4.dp
                )
            )
            .background(SettingsCardGrey)
            .clickable { onPickWorkAudio() }
            .padding(horizontal = 16.dp, vertical = 0.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontFamily = NType82FontFamily,
                fontSize = 20.sp,
                color = PaperWhite
            )
            if (workAudioUri != null || breakAudioUri != null) {
                Text(
                    text = buildString {
                        if (workAudioUri != null) append("Work: ${Uri.parse(workAudioUri).lastPathSegment?.take(20)}")
                        if (workAudioUri != null && breakAudioUri != null) append(" | ")
                        if (breakAudioUri != null) append("Break: ${Uri.parse(breakAudioUri).lastPathSegment?.take(20)}")
                    },
                    fontFamily = NType82FontFamily,
                    fontSize = 12.sp,
                    color = PaperWhite.copy(alpha = 0.6f)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(33.dp)
                .clip(CircleShape)
                .border(2.dp, PaperWhite, CircleShape)
                .clickable { onPickWorkAudio() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                fontFamily = NType82FontFamily,
                fontSize = 35.sp,
                color = PaperWhite,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ActionRow(
    label: String,
    onClick: () -> Unit,
    isFirst: Boolean,
    isLast: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(
                RoundedCornerShape(
                    topStart = if (isFirst) 19.dp else 4.dp,
                    topEnd = if (isFirst) 19.dp else 4.dp,
                    bottomStart = if (isLast) 19.dp else 4.dp,
                    bottomEnd = if (isLast) 19.dp else 4.dp
                )
            )
            .background(SettingsCardGrey)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 0.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = NType82FontFamily,
            fontSize = 20.sp,
            color = PaperWhite,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun Divider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(SettingsDividerGrey)
    )
}

@Composable
fun HelperText(text: String) {
    Text(
        text = text,
        fontFamily = NType82FontFamily,
        fontSize = 12.sp,
        color = PaperWhite.copy(alpha = 0.4f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Preview(
    name = "Settings Screen",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = 411,
    heightDp = 891,
    showSystemUi = true
)
@Composable
private fun SettingsScreenPreview() {
    com.nothing.nothingpomodoro.ui.theme.NothingPomodoroTheme {
        androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize(), color = Black) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Black)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp)
            ) {
                Spacer(modifier = Modifier.height(56.dp))

                // Page Heading
                Text(
                    text = "Settings",
                    fontFamily = DotMatrixFontFamily,
                    fontSize = 48.sp,
                    color = PaperWhite,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(32.dp))

                // SECTION 2 — TIMER
                SectionLabel(text = "Timer")
                Spacer(modifier = Modifier.height(10.dp))

                SettingRow(
                    label = "Auto Start Session",
                    checked = true,
                    onCheckedChange = {},
                    isFirst = true,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                SettingRow(
                    label = "Skip Break",
                    checked = false,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = true
                )

                Spacer(modifier = Modifier.height(28.dp))

                // SECTION 3 — DISPLAY
                SectionLabel(text = "Display")
                Spacer(modifier = Modifier.height(10.dp))

                SettingRow(
                    label = "Always On Display",
                    checked = false,
                    onCheckedChange = {},
                    enabled = true,
                    isFirst = true,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                SettingRow(
                    label = "Keep The Screen On",
                    checked = true,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = true
                )

                Spacer(modifier = Modifier.height(28.dp))

                // SECTION 4 — SOUND
                SectionLabel(text = "Sound")
                Spacer(modifier = Modifier.height(10.dp))

                SettingRow(
                    label = "Timer Ticking",
                    checked = true,
                    onCheckedChange = {},
                    isFirst = true,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                SettingRow(
                    label = "Timer Start Reminder",
                    checked = false,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                SettingRow(
                    label = "Timer End Reminder",
                    checked = true,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                SettingRow(
                    label = "Haptic Feedback",
                    checked = false,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                SettingRow(
                    label = "Background Music",
                    checked = false,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = true
                )

                Spacer(modifier = Modifier.height(28.dp))

                // SECTION 5 — DATA STORE
                SectionLabel(text = "Data Store")
                Spacer(modifier = Modifier.height(10.dp))

                ActionRow(
                    label = "Backup Data",
                    onClick = {},
                    isFirst = true,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                ActionRow(
                    label = "Import Data",
                    onClick = {},
                    isFirst = false,
                    isLast = true
                )

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}
