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
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nothing.nothingpomodoro.ui.interaction.smoothClick
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.layout.asp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nothing.nothingpomodoro.model.BackupData
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.DarkGrey
import com.nothing.nothingpomodoro.ui.theme.DotMatrixFontFamily
import com.nothing.nothingpomodoro.ui.theme.NType82FontFamily
import com.nothing.nothingpomodoro.ui.theme.PaperWhite
import com.nothing.nothingpomodoro.ui.theme.SettingsDividerGrey
import com.nothing.nothingpomodoro.ui.theme.SignatureRed
import com.nothing.nothingpomodoro.ui.viewmodel.SettingsViewModel

/** Material 3 [Switch] track width — used to align trailing controls in stacked rows. */
private const val SETTINGS_SWITCH_TRACK_WIDTH_DP = 52
private const val SETTINGS_DIALOG_ACTION_BUTTON_WIDTH_DP = 64
private const val SETTINGS_DIALOG_ACTION_BUTTON_HEIGHT_DP = 25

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
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val showRestoreDialog by viewModel.showRestoreDialog.collectAsStateWithLifecycle()
    
    // Log when showRestoreDialog changes
    androidx.compose.runtime.LaunchedEffect(showRestoreDialog) {
        Log.d("SettingsScreen", "Observed showRestoreDialog = $showRestoreDialog")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .verticalScroll(rememberScrollState())
            .padding(start = adp(40), end = adp(40))
    ) {
        Spacer(modifier = Modifier.height(adp(118)))

        // Page Heading
        Text(
            text = "Settings",
            fontFamily = DotMatrixFontFamily,
            fontSize = asp(40),
            color = PaperWhite,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(adp(40)))

        // SECTION 2 — TIMER
        SectionLabel(text = "Timer")
        Spacer(modifier = Modifier.height(adp(10)))

        // Timer Settings Rows
        SettingRow(
            label = "Auto-Start Session",
            checked = settings.autoStartSession,
            onCheckedChange = { viewModel.setAutoStartSession(it) },
            isFirst = true,
            isLast = false
        )
        Spacer(modifier = Modifier.height(adp(3)))
        SettingRow(
            label = "Skip Break",
            checked = settings.skipBreak,
            onCheckedChange = { viewModel.setSkipBreak(it) },
            isFirst = false,
            isLast = true
        )

        Spacer(modifier = Modifier.height(adp(28)))

        // SECTION 3 — DISPLAY
        SectionLabel(text = "Display")
        Spacer(modifier = Modifier.height(adp(10)))

        // Display Settings Rows
        SettingRow(
            label = "Keep Screen On",
            checked = settings.keepScreenAwake,
            onCheckedChange = {
                viewModel.setKeepScreenAwake(it)
                if (!it) viewModel.setAlwaysOnDisplay(false)
            },
            isFirst = true,
            isLast = false
        )
        Spacer(modifier = Modifier.height(adp(3)))
        // Always On Display - Single expandable card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(
                    RoundedCornerShape(
                        topStart = adp(4),
                        topEnd = adp(4),
                        bottomStart = adp(19),
                        bottomEnd = adp(19)
                    )
                )
                .background(DarkGrey)
        ) {
            // Toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(adp(56))
                    .padding(horizontal = adp(16), vertical = adp(0)),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Always On Display",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(20),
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
                Spacer(modifier = Modifier.height(adp(0)))
                Text(
                    text = "*Requires \"Keep Screen On\" to be enabled.",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(14),
                    color = PaperWhite.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = adp(16))
                )
                Spacer(modifier = Modifier.height(adp(12)))
            }
        }

        Spacer(modifier = Modifier.height(adp(28)))

        // SECTION 4 — SOUND
        SectionLabel(text = "Sound")
        Spacer(modifier = Modifier.height(adp(10)))

        // Sound Settings Rows
        SettingRow(
            label = "Timer Ticking",
            checked = settings.timerTicking,
            onCheckedChange = { viewModel.setTimerTicking(it) },
            isFirst = true,
            isLast = false
        )
        Spacer(modifier = Modifier.height(adp(3)))
        SettingRow(
            label = "Start Reminder",
            checked = settings.beepSound,
            onCheckedChange = { viewModel.setBeepSound(it) },
            isFirst = false,
            isLast = false
        )
        Spacer(modifier = Modifier.height(adp(3)))
        SettingRow(
            label = "End Reminder",
            checked = settings.timerEndReminder,
            onCheckedChange = { viewModel.setTimerEndReminder(it) },
            isFirst = false,
            isLast = false
        )
        Spacer(modifier = Modifier.height(adp(3)))
        SettingRow(
            label = "Haptic Feedback",
            checked = settings.hapticFeedback,
            onCheckedChange = { viewModel.setHapticFeedback(it) },
            isFirst = false,
            isLast = false
        )
        Spacer(modifier = Modifier.height(adp(3)))
        
        // Background Music - Single expandable card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(
                    RoundedCornerShape(
                        topStart = adp(4),
                        topEnd = adp(4),
                        bottomStart = adp(19),
                        bottomEnd = adp(19)
                    )
                )
                .background(DarkGrey)
        ) {
            // Toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(adp(56))
                    .padding(horizontal = adp(16), vertical = adp(0)),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Background Music",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(20),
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
                Spacer(modifier = Modifier.height(adp(0)))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(adp(56))
                        .padding(horizontal = adp(16), vertical = adp(0)),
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
                            fontSize = asp(16),
                            color = PaperWhite.copy(alpha = if (filename != null) 1.0f else 0.6f),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier.width(adp(SETTINGS_SWITCH_TRACK_WIDTH_DP)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(adp(28))
                                .clip(RoundedCornerShape(adp(7)))
                                .background(Color(0xFF666666))
                                .smoothClick {
                                    onPickWorkAudio { uri ->
                                        uri?.let { viewModel.setWorkAudioUriWithFilenameExtraction(it) }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add Work Audio",
                                tint = PaperWhite,
                                modifier = Modifier.size(adp(19))
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(adp(28)))

        // SECTION 5 — DATA STORE
        SectionLabel(text = "Data")
        Spacer(modifier = Modifier.height(adp(10)))

        // Data Store Rows
        ActionRow(
            label = "Backup Data",
            onClick = { onExportBackup() },
            isFirst = true,
            isLast = false
        )
        Spacer(modifier = Modifier.height(adp(3)))
        ActionRow(
            label = "Import Data",
            onClick = { onImportBackup() },
            isFirst = false,
            isLast = true
        )

        Spacer(modifier = Modifier.height(adp(40)))
    }

    // Restore Confirmation Dialog
    if (showRestoreDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.dismissRestoreDialog() },
            shape = RoundedCornerShape(adp(17)),
            title = {
                Text(
                    text = "Restore Backup",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(20),
                    color = PaperWhite
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "This will replace your current app data with the selected backup.",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(16),
                        lineHeight = asp(22),
                        color = PaperWhite.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(adp(14)))
                    Text(
                        text = "Your current tasks, settings, statistics and session history will be replaced.",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(16),
                        lineHeight = asp(22),
                        color = PaperWhite.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(adp(14)))
                    Text(
                        text = "This action cannot be undone.",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(16),
                        lineHeight = asp(22),
                        color = PaperWhite.copy(alpha = 0.8f)
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(adp(8))) {
                    Box(
                        modifier = Modifier
                            .size(
                                width = adp(SETTINGS_DIALOG_ACTION_BUTTON_WIDTH_DP),
                                height = adp(SETTINGS_DIALOG_ACTION_BUTTON_HEIGHT_DP)
                            )
                            .clip(RoundedCornerShape(adp(25)))
                            .background(Color(0xFF666666))
                            .clickable { viewModel.dismissRestoreDialog() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancel",
                            fontFamily = NType82FontFamily,
                            fontSize = asp(13),
                            color = PaperWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(
                                width = adp(SETTINGS_DIALOG_ACTION_BUTTON_WIDTH_DP),
                                height = adp(SETTINGS_DIALOG_ACTION_BUTTON_HEIGHT_DP)
                            )
                            .clip(RoundedCornerShape(adp(25)))
                            .background(SignatureRed)
                            .clickable {
                                frontPageViewModel?.let { viewModel.restoreBackup(it) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Restore",
                            fontFamily = NType82FontFamily,
                            fontSize = asp(13),
                            color = PaperWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            containerColor = DarkGrey
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = NType82FontFamily,
        fontSize = asp(14),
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
            .background(DarkGrey)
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
            .height(adp(56))
            .clip(
                RoundedCornerShape(
                    topStart = if (isFirst) adp(19) else adp(4),
                    topEnd = if (isFirst) adp(19) else adp(4),
                    bottomStart = if (isLast) adp(19) else adp(4),
                    bottomEnd = if (isLast) adp(19) else adp(4)
                )
            )
            .background(DarkGrey)
            .padding(horizontal = adp(16), vertical = adp(0)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = NType82FontFamily,
            fontSize = asp(20),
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
            .height(adp(56))
            .clip(
                RoundedCornerShape(
                    topStart = if (isFirst) adp(19) else adp(4),
                    topEnd = if (isFirst) adp(19) else adp(4),
                    bottomStart = if (isLast) adp(19) else adp(4),
                    bottomEnd = if (isLast) adp(19) else adp(4)
                )
            )
            .background(DarkGrey)
            .smoothClick(onClick = onPickWorkAudio)
            .padding(horizontal = adp(16), vertical = adp(0)),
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
                fontSize = asp(20),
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
                    fontSize = asp(12),
                    color = PaperWhite.copy(alpha = 0.6f)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(adp(33))
                .clip(CircleShape)
                .border(adp(2), PaperWhite, CircleShape)
                .smoothClick(onClick = onPickWorkAudio),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                fontFamily = NType82FontFamily,
                fontSize = asp(35),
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
            .height(adp(56))
            .clip(
                RoundedCornerShape(
                    topStart = if (isFirst) adp(19) else adp(4),
                    topEnd = if (isFirst) adp(19) else adp(4),
                    bottomStart = if (isLast) adp(19) else adp(4),
                    bottomEnd = if (isLast) adp(19) else adp(4)
                )
            )
            .background(DarkGrey)
            .smoothClick(onClick = onClick)
            .padding(horizontal = adp(16), vertical = adp(0)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = NType82FontFamily,
            fontSize = asp(20),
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
            .height(adp(1))
            .background(SettingsDividerGrey)
    )
}

@Composable
fun HelperText(text: String) {
    Text(
        text = text,
        fontFamily = NType82FontFamily,
        fontSize = asp(12),
        color = PaperWhite.copy(alpha = 0.4f),
        modifier = Modifier.padding(horizontal = adp(16), vertical = adp(8))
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
                    .padding(start = adp(40), end = adp(40))
            ) {
                Spacer(modifier = Modifier.height(adp(56)))

                // Page Heading
                Text(
                    text = "Settings",
                    fontFamily = DotMatrixFontFamily,
                    fontSize = asp(48),
                    color = PaperWhite,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(adp(32)))

                // SECTION 2 — TIMER
                SectionLabel(text = "Timer")
                Spacer(modifier = Modifier.height(adp(10)))

                SettingRow(
                    label = "Auto-Start Session",
                    checked = true,
                    onCheckedChange = {},
                    isFirst = true,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(adp(3)))
                SettingRow(
                    label = "Skip Break",
                    checked = false,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = true
                )

                Spacer(modifier = Modifier.height(adp(28)))

                // SECTION 3 — DISPLAY
                SectionLabel(text = "Display")
                Spacer(modifier = Modifier.height(adp(10)))

                SettingRow(
                    label = "Keep Screen On",
                    checked = true,
                    onCheckedChange = {},
                    isFirst = true,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(adp(3)))
                SettingRow(
                    label = "Always On Display",
                    checked = false,
                    onCheckedChange = {},
                    enabled = true,
                    isFirst = false,
                    isLast = true
                )

                Spacer(modifier = Modifier.height(adp(28)))

                // SECTION 4 — SOUND
                SectionLabel(text = "Sound")
                Spacer(modifier = Modifier.height(adp(10)))

                SettingRow(
                    label = "Timer Ticking",
                    checked = true,
                    onCheckedChange = {},
                    isFirst = true,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(adp(3)))
                SettingRow(
                    label = "Start Reminder",
                    checked = false,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(adp(3)))
                SettingRow(
                    label = "End Reminder",
                    checked = true,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(adp(3)))
                SettingRow(
                    label = "Haptic Feedback",
                    checked = false,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(adp(3)))
                SettingRow(
                    label = "Background Music",
                    checked = false,
                    onCheckedChange = {},
                    isFirst = false,
                    isLast = true
                )

                Spacer(modifier = Modifier.height(adp(28)))

                // SECTION 5 — DATA STORE
                SectionLabel(text = "Data")
                Spacer(modifier = Modifier.height(adp(10)))

                ActionRow(
                    label = "Backup Data",
                    onClick = {},
                    isFirst = true,
                    isLast = false
                )
                Spacer(modifier = Modifier.height(adp(3)))
                ActionRow(
                    label = "Import Data",
                    onClick = {},
                    isFirst = false,
                    isLast = true
                )

                Spacer(modifier = Modifier.height(adp(40)))
            }
        }
    }
}
