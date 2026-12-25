# DailyFlow Android

Dark-cinematic productivity app starter built with Kotlin and Jetpack Compose.

## Starter features
- Dark dashboard with daily progress
- Add, complete and delete tasks
- Calendar month overview
- Pomodoro focus timer
- Habit checklist
- AI assistant interface placeholder
- Bottom navigation

## Build
Open in Android Studio with JDK 17 and let Gradle sync. Run the `app` configuration on an emulator or device.

Command line: `gradle assembleDebug`

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Production roadmap
This is an initial prototype, not a production-ready release. Tasks and habit selections are in memory and reset after process recreation. Next steps: add Room/DataStore persistence, speech recognition implementation, WorkManager reminders, date-specific task scheduling, secure AI backend integration, tests and release signing. Never embed private AI API keys in the APK.
