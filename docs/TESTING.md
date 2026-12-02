# Testing and build status

## Backend

From `backend/`:

```powershell
python -m pytest -q
python -m compileall -q app migrations scripts
```

Latest result: **17 passed**; `python -m compileall -q app migrations scripts` passed. Coverage includes health, owner isolation and CRUD, Decimal summaries, refresh rotation/replay rejection, transfers, API-token scopes/revocation, idempotent sync/conflicts/retry deletion, password reset/deletion, admin authorization/audit/last-super-admin guard, restore and CSV/PDF exports, settings/FY/trends, filtered admin financial reports/audit details, and hosted PostgreSQL URL normalization. Tests use isolated SQLite; live Supabase integration remains unverified. Docker Compose PostgreSQL smoke test could not start because the Docker Desktop engine is not running in this environment. Two pytest/Starlette compatibility warnings may appear from installed dependencies.

## Admin

From `admin/`:

```powershell
npm install
npm run build
npm audit --audit-level=moderate
```

Latest production build succeeded and the audit reported 0 vulnerabilities. Admin UI/component automation is not present.

## Android

From `android/`, with JDK 17 and Android SDK 35 installed:

```powershell
$env:JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot'
$env:JAVA_TOOL_OPTIONS='-Djdk.net.unixdomain.tmpdir=C:\Temp'
$env:ANDROID_HOME='D:\Android\AndroidSDK'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
.\gradlew.bat --no-daemon testDebugUnitTest assembleDebug assembleRelease
```

Latest unit tests and debug/release assembly succeeded. The debug APK installed and resumed on the API 37 emulator; reports and settings screens were captured. The emulator showed a transient System UI cold-start prompt, which was dismissed before the app screens rendered. This was a UI launch check, not a complete signed-in sync/restore scenario. No live Google account/OAuth verification has been performed.

Built files: `android/app/build/outputs/apk/debug/app-debug.apk` (~15.3 MB) and `android/app/build/outputs/apk/release/app-release-unsigned.apk` (~9.0 MB). Release is unsigned. Debug targets emulator API `http://10.0.2.2:8000/api/v1/`; release uses the placeholder until configured. Release URL injection was verified with a sample HTTPS URL; set `-PexpenseApiBaseUrl="https://<your-api-host>/api/v1/"` for the hosted release.

## Migrations

Run `alembic upgrade head` from `backend/` with `DATABASE_URL` set. Fresh SQLite migration smoke check reached `0004_audit_details` on 2026-12-02. Back up production data before schema upgrades.

## Not verified

- PostgreSQL/Compose startup and integration (Docker Desktop engine unavailable in this environment), real Android device, app process-kill/reboot sync recovery, and complete authenticated client/API sync.
- Google OAuth/Drive with owner credentials, public deployment/TLS, production secret rotation, SMTP delivery, and release signing.
- Calendar-month local backup cadence (long periods are fixed-day intervals); scheduled Drive uploads (Drive actions are manual).
