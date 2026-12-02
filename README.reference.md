# Pocket Ledger

An offline-first expense tracker monorepo with an Android app, FastAPI backend, and separate Next.js admin panel. Android keeps records in Room and syncs through the API when available. Users can run the core tracker without signing in.

## Components

- `android/`: Kotlin, Jetpack Compose/Material 3, Room, Retrofit/OkHttp, WorkManager, DataStore, Keystore token encryption, local exports and backup, and optional Google Drive app-folder backups.
- `backend/`: FastAPI, SQLAlchemy, Alembic, user-scoped APIs, PostgreSQL-compatible schema, reports, exports, sync, and admin endpoints.
- `admin/`: responsive Next.js/TypeScript admin console. Admin authorization is enforced by the API.

See `docs/PROGRESS.md` for verified scope and remaining work.

For managed hosting with Supabase PostgreSQL and Render API/admin services, follow `docs/DEPLOYMENT_SUPABASE_RENDER.md` and the root `render.yaml` Blueprint.

## Run the API

Python 3.11+ is required. From the repository root in PowerShell:

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -e .
$env:JWT_SECRET = (python -c "import secrets; print(secrets.token_urlsafe(48))")
uvicorn app.main:app --reload
```

SQLite is the local default. For PostgreSQL, use the Compose service with `docker compose up -d db` and set `DATABASE_URL` (see `.env.example`). Use `alembic upgrade head` for schema migrations.

Password recovery email requires `SMTP_HOST`, `SMTP_PORT`, `SMTP_FROM`, and optionally SMTP credentials; set `PUBLIC_APP_URL` to the deployed web origin so links resolve to `/reset`. Without SMTP, registration/login still work and reset requests return a configuration error.

Provision the first administrator explicitly:

```powershell
$env:ADMIN_EMAIL = "admin@example.com"
$env:ADMIN_PASSWORD = "use-a-long-unique-password"
python scripts/create_admin.py
```

## Run the admin console

```powershell
cd admin
npm install
npm run dev
```

The API defaults to `http://localhost:8000/api/v1`. Set `NEXT_PUBLIC_API_URL` if needed. Sign in with the provisioned admin.

## Build Android

Open `android/` in Android Studio, or build with JDK 17 and Android SDK 35 using `android/gradlew.bat`. In this environment, set `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Temp` before Gradle; see `docs/ENVIRONMENT.md`. Debug uses emulator API `http://10.0.2.2:8000/api/v1/`; release uses a placeholder URL that must be replaced for deployment.

Configure Google Drive OAuth in Google Cloud and enable Drive API before using Drive backups. The integration stores JSON files in the hidden app-specific folder. It was compiled but has not been verified with a real OAuth account.

## Verification

- Backend: `cd backend; python -m pytest -q`
- Admin: `cd admin; npm run build; npm audit --audit-level=moderate`
- Android: `cd android; .\gradlew.bat testDebugUnitTest assembleDebug assembleRelease`

Test/build status and environment limitations are recorded in `docs/TESTING.md` and `docs/ENVIRONMENT.md`. Use a high-entropy production `JWT_SECRET`, HTTPS, database backups, and a separately managed Android signing key. Do not commit secrets, private databases, or signing material.
