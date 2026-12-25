# DailyFlow Android

Dark-cinematic productivity app built with Kotlin, Jetpack Compose and Firebase.

## Firebase cloud sync setup

DailyFlow includes email/password authentication and real-time task sync across Android phones.

1. Create a Firebase project: https://console.firebase.google.com/
2. Add an Android app with package name `com.dailyflow.app`.
3. Enable **Authentication → Sign-in method → Email/Password**.
4. Create a **Cloud Firestore** database.
5. Download `google-services.json` and place it at `app/google-services.json`.
6. Publish the Firestore security rules from `firestore.rules`.
7. Build and install the app on each phone. Register an account once, then sign in with the same email/password on every phone.

The Google Services Gradle plugin is applied automatically when `app/google-services.json` exists. The project can compile without this file, but Firebase login and sync require the Firebase configuration before running the app.

## Cloud-synced now
- Email/password account creation and sign-in
- Add, complete and delete tasks
- Real-time task updates on every signed-in device
- User data isolated by Firebase Authentication UID

## Still local / not yet cloud-synced
Habits and focus sessions remain demo/local UI. AI chat is a placeholder. Reminders and voice task entry are not implemented. Never embed private AI API keys in the APK.

## Build
Open in Android Studio with JDK 17 or run `gradle assembleDebug`.
APK output: `app/build/outputs/apk/debug/app-debug.apk`.
