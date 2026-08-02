package com.nothing.nothingpomodoro.model

import kotlinx.serialization.Serializable

@Serializable
data class SessionRecord(
    val date: String,
    val taskId: String,
    val workSeconds: Int,
    val breakSeconds: Int
)

@Serializable
data class BackupStatistics(
    val totalFocusMinutes: Int = 0,
    val totalSessions: Int = 0
)

@Serializable
data class BackupSettings(
    val autoStartSession: Boolean = false,
    val skipBreak: Boolean = false,
    val alwaysOnDisplay: Boolean = false,
    val keepScreenAwake: Boolean = false,
    val timerTicking: Boolean = false,
    val beepSound: Boolean = true,
    val timerEndReminder: Boolean = true,
    val hapticFeedback: Boolean = false,
    val backgroundMusic: Boolean = false
)

@Serializable
data class BackupWorkspace(
    val selectedTaskId: String? = null,
    val currentMode: TimerMode,
    val currentSet: Int = 1
)

@Serializable
data class BackupData(
    // Versioning information
    val backupVersion: Int = 1,
    val appVersion: String,
    val createdAt: String, // ISO 8601 timestamp (e.g., "2026-07-28T22:11:00Z")
    
    // Tasks
    val tasks: List<Task> = emptyList(),
    
    // Dashboard / Statistics
    val statistics: BackupStatistics = BackupStatistics(),
    
    // Session History
    val sessions: List<SessionRecord> = emptyList(),
    
    // Settings
    val settings: BackupSettings,
    
    // Current Workspace
    val workspace: BackupWorkspace
)
