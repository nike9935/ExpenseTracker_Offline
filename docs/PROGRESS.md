# Progress checkpoint — 2026-12-02

## Delivered

- FastAPI API with Argon2 authentication, JWT access and rotating refresh tokens, password reset, account deletion, personal API tokens, owner-isolated CRUD, transfers, Decimal reports, exports, validated backup restore, sync, user settings, admin roles and audit logs.
- PostgreSQL-compatible SQLAlchemy models use `NUMERIC(14,2)` for money. Alembic migrations currently reach `0004_audit_details`; Compose defines PostgreSQL 16. SQLite is used for local development and automated API tests.
- Android Kotlin/Compose app uses Room as the local source of truth. It supports offline transactions, accounts, categories and transfers; sync queue/conflicts; API tokens; CSV/PDF/JSON export and restore; configurable local backup scheduling, backup history/restore/delete, completion notifications, manual Drive backup actions, password-confirmed account deletion, editable currency/FY/date/theme preferences, and local reports for preset/custom ranges with currency-separated totals.
- Next.js admin console supports authentication, user search/status/role controls, currency-separated platform metrics, and audited per-user financial history, date/currency/type/category/account filters, category reports, settings, and audit history.
- Development dependencies are installed: Python, Node/npm, JDK 17, Android SDK API 35, Gradle wrapper 8.9. See `docs/ENVIRONMENT.md`.
- Supabase/Render deployment preparation is in place: Render Blueprint for API/admin, PostgreSQL URL normalization for psycopg 3 with TLS, explicit first-super-admin setup script, and a release API URL Gradle setting. Cloud services are not connected yet because project URLs and account configuration remain owner-controlled.

## Verification completed

- Backend: `python -m pytest -q` — 17 passed. `python -m compileall -q app migrations scripts` passed. Fresh SQLite Alembic upgrade reached `0004_audit_details`.
- Admin: production Next.js build succeeded; `npm audit --audit-level=moderate` reported 0 vulnerabilities.
- Android: `testDebugUnitTest assembleDebug assembleRelease` succeeded. Debug APK installed and the app resumed on the API 37 emulator. Captured reports and settings screens show the app rendered; a transient Android System UI “isn't responding” prompt appeared during the emulator's cold start and was dismissed. This does not establish end-to-end account/sync behavior.
- Room unit tests cover persistence, minor-unit amounts/tombstones, backup validation, and selected currency/date behavior.

## External or remaining limitations

- PostgreSQL/Compose service integration, a physical-device run, process-kill/reboot sync recovery, and complete authenticated Android-to-API sync have not been exercised.
- Local PostgreSQL Compose check was attempted, but Docker Desktop's engine was not running, so the container could not start. The same schema migration runs automatically on Render's API startup once a Supabase URL is configured.
- Google OAuth/Drive upload, listing, expiry, and restore need owner-provided Google Cloud configuration and a live account. Drive backup is manual; local scheduled backup is independent.
- Supabase database, Render services, and hosted Android API are not yet deployed. Follow `docs/DEPLOYMENT_SUPABASE_RENDER.md` to create projects, set private variables, migrate the database, and build an APK for the assigned Render URL.
- Scheduled local intervals use fixed elapsed days for long intervals (30/60/90 days), not calendar-month recurrence. A start date/time can be selected; retention keeps up to ten app-private copies.
- Password reset email requires SMTP settings. Production API hostname/TLS, Google OAuth consent, and Android signing key require deployment-owner configuration.
- Admin automated UI/component tests are not present. Platform financial totals are separated by currency; totals across currencies must not be interpreted as one amount.

## Resuming

Use `docs/TESTING.md` for verification commands and `docs/ENVIRONMENT.md` for installed tool paths. Configure external credentials/services only in local environment files; do not commit secrets, user databases, or signing keys.
