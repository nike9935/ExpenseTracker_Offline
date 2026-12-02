# Environment report

Observed 2026-12-02 on Windows 11, PowerShell; repository at `D:\Projects\ExpenseTracker`.

| Tool | Installed / verified |
| --- | --- |
| Git | 2.56.0.windows.4 |
| Python | 3.11.9; backend test dependencies available |
| Node/npm | Node 26.14.0 from Codex runtime; npm installed under `C:\Program Files\nodejs` (may not appear in existing PowerShell PATH) |
| Java | Temurin JDK 17.0.21 at `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot` |
| Android Studio | `D:\Android\Android Studio`, version 2026.2.2.11 |
| Android SDK | `D:\Android\AndroidSDK`; API 35, Build Tools 35.0.0 (AGP installs 34.0.0 as needed), platform tools 37.0.3 |
| Gradle | Wrapper 8.9 in `android/gradlew.bat`; distribution checksum pinned |
| PostgreSQL | No local CLI/service verified; Docker Compose config provides PostgreSQL 16 |
| Docker | 29.7.2 |
| Emulator | No configured AVD/emulator package was found during the final check; no device smoke test recorded |
| Internet | Package downloads and official Gradle/Android dependency downloads succeeded |

### Windows Java selector workaround

Gradle's Java runtime needs a writable Unix-domain socket temp folder in this environment. Create `C:\Temp` if missing and set `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Temp` before Gradle. The variable was set at user scope. Fresh shells can have stale PATH, so explicitly add JDK `bin` and `C:\Program Files\nodejs` when needed.

Android SDK command-line tools print an SDK XML v4 compatibility warning with this Studio installation; Android Gradle builds complete despite it. No Google OAuth credentials or signing key were installed or generated. Production release is not signed with an app-owner key.

### Google Drive setup

For Drive backup, enable the Google Drive API in the app owner's Google Cloud project, configure the OAuth consent screen, and create an Android OAuth client for application ID `com.example.expensetracker`. Register the SHA-1 fingerprint for the signing certificate used for the installed build (the local Gradle `signingReport` task reports it). The app requests only the `drive.appdata` scope and uses the hidden app-specific folder. Drive APIs and OAuth behavior require testing on a device with Google Play services and an account added by the app owner.
