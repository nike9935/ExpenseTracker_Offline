# Pocket Ledger Offline

A private Android expense tracker built to run entirely on your phone. Transactions, accounts, categories, preferences, exports, and automatic backups stay in app-private local storage. The app does not request Android's `INTERNET` permission and contains no online database, API, Google Drive, or account sign-in integration.

## Features

- Overview, transaction activity, reports, accounts, income, expenses, and transfers
- Create and edit transactions, categories, and accounts
- Local JSON backup and restore, plus CSV and PDF exports through Android's file picker
- Scheduled automatic local backups (up to 10 retained copies), with restore and delete controls
- Currency, financial year, date format, appearance, and backup notification preferences

## Build the Android app

Open `android/` in Android Studio, or build on Windows with JDK 17 and Android SDK 35:

```powershell
cd android
.\gradlew.bat assembleDebug
```

The installable debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

Automatic backups use Android WorkManager and can run later than the selected time if the phone is powered off, under battery restrictions, or the OS defers background work. Copies are private to the app; export a JSON backup with the file picker to keep a separate offline copy outside the app.
