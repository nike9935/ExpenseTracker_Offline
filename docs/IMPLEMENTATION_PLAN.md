# Implementation checklist

- [x] Inspect workspace and set up required Python, Node/npm, JDK, Android SDK, and Gradle wrapper.
- [x] Initialize monorepo/Git hygiene and document environment configuration.
- [x] Build FastAPI authentication, password recovery, account deletion, owner-isolated CRUD, accounts/categories, Decimal reports, exports, restore, sync, API tokens, and admin roles/audit.
- [x] Add Alembic revisions and Docker Compose PostgreSQL service.
- [x] Build Android Compose/Room transaction (including chosen date), account, category, dashboard, search, offline queue, WorkManager sync, conflict UI, local export/restore, scheduled backup intervals, API-token controls, and Google Drive app-folder actions.
- [x] Build responsive Next.js admin console for sign-in, currency-separated metrics, user search/status/role, financial history, and audit log.
- [x] Add targeted backend and Room unit coverage; build admin web and Android variants.
- [x] Build all Android variants, run Room unit tests, install and launch debug APK on API 37 emulator.
- [ ] Run PostgreSQL integration and emulator/device end-to-end sync checks.
- [ ] Exercise Google OAuth/Drive with configured owner credentials; implement cloud scheduled backups if required.
- [x] Add password-confirmed Android account deletion.
- [x] Add editable Android preferences, custom-period offline reports, account/category editing, scheduled backup notifications, and backup history/restore/delete.
- [ ] Configure production HTTPS/API domain, Google OAuth consent, and owner signing key before public deployment.
- [x] Record final Android build output and verification results.
- [x] Prepare Supabase/Render deployment Blueprint, PostgreSQL driver/TLS URL handling, production API URL build configuration, and first-admin provisioning script.
- [ ] Create owner Supabase/Render projects, set private service values, perform live migrations and integration checks, configure Google OAuth, and sign the release APK.
- [x] Commit the verified checkpoint after final verification.
