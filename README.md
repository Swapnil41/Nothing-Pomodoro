# Nothing Pomodoro

A minimalist Android Pomodoro timer built with **Kotlin** and **Jetpack Compose**. Nothing Pomodoro combines focus sessions, activity management, session statistics, and practical customization in a dark, dot-matrix-inspired interface.

This is an independently developed personal Android project. It has been built, installed, and tested on a physical Android device.

## Screenshots

### Main timer

The main screen includes the timer, activity selection, session controls, and quick access to the dashboard and settings.

![Nothing Pomodoro main screen](screenshots/main-page.webp)

### Dashboard

Review activity time and session summaries across days.

![Nothing Pomodoro dashboard](screenshots/dashboard.webp)

### Settings

Configure timer behavior, display options, sound and haptic feedback, and app data backup or import.

![Nothing Pomodoro settings](screenshots/settings.webp)

### Notification controls

Control an active timer from the Android notification shade.

![Nothing Pomodoro notification](screenshots/notification.webp)

### Home-screen widget

View and control the timer from the Android home screen.

![Nothing Pomodoro home-screen widget](screenshots/pomodoro-widget.webp)

### Add an activity

Create an activity, set its session repetition, and choose an icon.

![Add activity screen](screenshots/add-activity.webp)

### Restore backup

Restore app data from a selected backup. The app warns that restoring replaces current tasks, settings, statistics, and session history.

![Restore backup confirmation](screenshots/restore-backup.webp)

## Features

- Pomodoro-style work and break timer
- Custom activities with configurable session repetition and icons
- Dashboard with activity-time summaries and history
- Timer controls from an Android notification
- Home-screen timer widget
- Settings for auto-start, skipping breaks, keeping the screen on, and supported sound and haptic feedback
- Data backup and import/restore
- Dark interface with a dot-matrix-inspired timer display

## Built with

- **Kotlin**
- **Jetpack Compose** and Material 3
- **AndroidX ViewModel**
- **DataStore Preferences** for preferences
- **Room** for local session data
- **Navigation Compose**
- **Gradle Kotlin DSL**

## Requirements

- Android 8.0 (API 26) or newer
- Android Studio to build from source

## Build from source

1. Clone the repository:

   ```bash
   git clone https://github.com/Swapnil41/Nothing-Pomodoro.git
   ```

2. Open the project in Android Studio.
3. Allow Gradle sync to finish.
4. Run the `app` configuration on an emulator or connected Android device.

To build a debug APK in Android Studio, use **Build → Build Bundle(s) / APK(s) → Build APK(s)**. To generate a signed release APK, use **Build → Generate Signed Bundle / APK** and follow the wizard.

## Installation notes

A prebuilt APK is not currently included in this repository. Build the APK from source using the instructions above.

Android only allows an app update to install over an existing installation when the signing certificates are compatible. Keep the release keystore and its passwords in a safe place, and use the same signing key for future release updates.

## Project status

The app is working on a physical Android device. This repository documents a personal project; it is not presented as a Play Store release.

## Author

**Swapnil Majhi**  
GitHub: [@Swapnil41](https://github.com/Swapnil41)

---

If you encounter a problem or have a suggestion, you can open an issue in this repository.
