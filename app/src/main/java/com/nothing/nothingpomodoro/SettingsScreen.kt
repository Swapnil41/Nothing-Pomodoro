package com.nothing.nothingpomodoro

import android.net.Uri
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
    viewModel: SettingsViewModel = viewModel(),
    onBack: () -> Unit = {},
    onPickWorkAudio: (onResult: (Uri?) -> Unit) -> Unit = {},
    onPickBreakAudio: (onResult: (Uri?) -> Unit) -> Unit = {},
    onImportBackup: (onResult: (Uri?) -> Unit) -> Unit = {},
    getBackupData: () -> BackupData = { BackupData(tasks = emptyList(), sessions = emptyList()) }
) {
    val settings by viewModel.settings.collectAsState()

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

        SettingsCard(
            cornerRadius = 28.dp
        ) {
            SettingRow(
                label = "Auto Start Session",
                checked = settings.autoStartSession,
                onCheckedChange = { viewModel.setAutoStartSession(it) },
                isTopRow = true,
                isBottomRow = false
            )
            Divider()
            SettingRow(
                label = "Skip Break",
                checked = settings.skipBreak,
                onCheckedChange = { viewModel.setSkipBreak(it) },
                isTopRow = false,
                isBottomRow = true
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // SECTION 3 — DISPLAY
        SectionLabel(text = "Display")
        Spacer(modifier = Modifier.height(10.dp))

        SettingsCard(
            cornerRadius = 28.dp
        ) {
            SettingRow(
                label = "Always On Display",
                checked = settings.alwaysOnDisplay,
                onCheckedChange = { if (settings.keepScreenAwake) viewModel.setAlwaysOnDisplay(it) },
                enabled = settings.keepScreenAwake,
                isTopRow = true,
                isBottomRow = false
            )
            if (!settings.keepScreenAwake) {
                HelperText(text = "Requires \"Keep Screen Awake\" to be enabled.")
            }
            Divider()
            SettingRow(
                label = "Keep The Screen On",
                checked = settings.keepScreenAwake,
                onCheckedChange = { 
                    viewModel.setKeepScreenAwake(it)
                    if (!it) viewModel.setAlwaysOnDisplay(false)
                },
                isTopRow = false,
                isBottomRow = true
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // SECTION 4 — SOUND
        SectionLabel(text = "Sound")
        Spacer(modifier = Modifier.height(10.dp))

        SettingsCard(
            cornerRadius = 28.dp
        ) {
            SettingRow(
                label = "Timer Ticking",
                checked = settings.timerTicking,
                onCheckedChange = { viewModel.setTimerTicking(it) },
                isTopRow = true,
                isBottomRow = false
            )
            Divider()
            SettingRow(
                label = "Timer Start Reminder",
                checked = settings.beepSound,
                onCheckedChange = { viewModel.setBeepSound(it) },
                isTopRow = false,
                isBottomRow = false
            )
            Divider()
            SettingRow(
                label = "Timer End Reminder",
                checked = settings.timerEndReminder,
                onCheckedChange = { viewModel.setTimerEndReminder(it) },
                isTopRow = false,
                isBottomRow = false
            )
            Divider()
            SettingRow(
                label = "Haptic Feedback",
                checked = settings.hapticFeedback,
                onCheckedChange = { viewModel.setHapticFeedback(it) },
                isTopRow = false,
                isBottomRow = false
            )
            Divider()
            MusicPickerRow(
                label = "Background Music",
                workAudioUri = settings.workAudioUri,
                breakAudioUri = settings.breakAudioUri,
                onPickWorkAudio = { onPickWorkAudio { uri -> uri?.let { viewModel.setWorkAudioUri(it.toString()) } } },
                onPickBreakAudio = { onPickBreakAudio { uri -> uri?.let { viewModel.setBreakAudioUri(it.toString()) } } },
                isTopRow = false,
                isBottomRow = true
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // SECTION 5 — DATA STORE
        SectionLabel(text = "Data Store")
        Spacer(modifier = Modifier.height(10.dp))

        SettingsCard(
            cornerRadius = 28.dp
        ) {
            ActionRow(
                label = "Backup Data",
                onClick = { viewModel.exportBackup(getBackupData()) },
                isTopRow = true,
                isBottomRow = false
            )
            Divider()
            ActionRow(
                label = "Import Data",
                onClick = { onImportBackup { uri -> uri?.let { viewModel.importBackup(it.toString()) { } } } },
                isTopRow = false,
                isBottomRow = true
            )
        }

        Spacer(modifier = Modifier.height(40.dp))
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
    isTopRow: Boolean,
    isBottomRow: Boolean,
    enabled: Boolean = true
) {
    val cornerRadius = when {
        isTopRow && isBottomRow -> 28.dp
        isTopRow -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        isBottomRow -> RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
        else -> 0.dp
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .then(
                if (isTopRow && isBottomRow) {
                    Modifier.clip(RoundedCornerShape(28.dp))
                } else if (isTopRow) {
                    Modifier.clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                } else if (isBottomRow) {
                    Modifier.clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                } else {
                    Modifier
                }
            )
            .background(SettingsCardGrey)
            .padding(horizontal = 24.dp, vertical = 0.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = NType82FontFamily,
            fontSize = 16.sp,
            color = if (enabled) PaperWhite else PaperWhite.copy(alpha = 0.4f),
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(16.dp))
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
    isTopRow: Boolean,
    isBottomRow: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .then(
                if (isTopRow && isBottomRow) {
                    Modifier.clip(RoundedCornerShape(28.dp))
                } else if (isTopRow) {
                    Modifier.clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                } else if (isBottomRow) {
                    Modifier.clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                } else {
                    Modifier
                }
            )
            .background(SettingsCardGrey)
            .clickable { onPickWorkAudio() }
            .padding(horizontal = 24.dp, vertical = 0.dp),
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
                fontSize = 16.sp,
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
        Spacer(modifier = Modifier.width(16.dp))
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
    isTopRow: Boolean,
    isBottomRow: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .then(
                if (isTopRow && isBottomRow) {
                    Modifier.clip(RoundedCornerShape(28.dp))
                } else if (isTopRow) {
                    Modifier.clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                } else if (isBottomRow) {
                    Modifier.clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                } else {
                    Modifier
                }
            )
            .background(SettingsCardGrey)
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 0.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = NType82FontFamily,
            fontSize = 16.sp,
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
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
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

                SettingsCard(
                    cornerRadius = 28.dp
                ) {
                    SettingRow(
                        label = "Auto Start Session",
                        checked = true,
                        onCheckedChange = {},
                        isTopRow = true,
                        isBottomRow = false
                    )
                    Divider()
                    SettingRow(
                        label = "Skip Break",
                        checked = false,
                        onCheckedChange = {},
                        isTopRow = false,
                        isBottomRow = true
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // SECTION 3 — DISPLAY
                SectionLabel(text = "Display")
                Spacer(modifier = Modifier.height(10.dp))

                SettingsCard(
                    cornerRadius = 28.dp
                ) {
                    SettingRow(
                        label = "Always On Display",
                        checked = false,
                        onCheckedChange = {},
                        enabled = true,
                        isTopRow = true,
                        isBottomRow = false
                    )
                    Divider()
                    SettingRow(
                        label = "Keep Screen Awake",
                        checked = true,
                        onCheckedChange = {},
                        isTopRow = false,
                        isBottomRow = true
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // SECTION 4 — SOUND
                SectionLabel(text = "Sound")
                Spacer(modifier = Modifier.height(10.dp))

                SettingsCard(
                    cornerRadius = 28.dp
                ) {
                    SettingRow(
                        label = "Timer Ticking",
                        checked = true,
                        onCheckedChange = {},
                        isTopRow = true,
                        isBottomRow = false
                    )
                    Divider()
                    SettingRow(
                        label = "Timer Start Reminder",
                        checked = false,
                        onCheckedChange = {},
                        isTopRow = false,
                        isBottomRow = false
                    )
                    Divider()
                    SettingRow(
                        label = "Timer End Reminder",
                        checked = true,
                        onCheckedChange = {},
                        isTopRow = false,
                        isBottomRow = false
                    )
                    Divider()
                    SettingRow(
                        label = "Haptic Feedback",
                        checked = false,
                        onCheckedChange = {},
                        isTopRow = false,
                        isBottomRow = false
                    )
                    Divider()
                    MusicPickerRow(
                        label = "Background Music",
                        workAudioUri = null,
                        breakAudioUri = null,
                        onPickWorkAudio = {},
                        onPickBreakAudio = {},
                        isTopRow = false,
                        isBottomRow = true
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // SECTION 5 — DATA STORE
                SectionLabel(text = "Data Store")
                Spacer(modifier = Modifier.height(10.dp))

                SettingsCard(
                    cornerRadius = 28.dp
                ) {
                    ActionRow(
                        label = "Backup Data",
                        onClick = {},
                        isTopRow = true,
                        isBottomRow = false
                    )
                    Divider()
                    ActionRow(
                        label = "Import Data",
                        onClick = {},
                        isTopRow = false,
                        isBottomRow = true
                    )
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}
