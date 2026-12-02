# Security notes

- Passwords are Argon2-hashed. Access JWTs use `JWT_SECRET`; production startup requires a 32+ byte secret. Refresh tokens rotate and stored refresh records are revoked on logout/password change. Authentication endpoints use in-memory per-endpoint/IP rate limiting (15 attempts per minute).
- Every transaction/category/account lookup and write is filtered by authenticated `user_id`. Sync and export routes use the same authenticated user. Admin financial reads and administrative changes write audit entries.
- Monetary persistence/calculation uses SQL `NUMERIC` and Python `Decimal`; API amounts are serialized as decimal strings.
- Personal API token values are returned once and only SHA-256 digests are stored. Tokens carry read/write scopes, optional expiry, revocation, and last-used metadata.
- Password recovery uses a random, one-time 30-minute token stored only as a SHA-256 digest; it is emailed through configured SMTP and reset/password change revokes refresh sessions and personal API tokens. The web reset page uses a no-referrer policy.
- Android access and refresh tokens are encrypted by an Android Keystore-backed AES-GCM key before local persistence. TLS is required for deployed API endpoints; debug permits HTTP only for emulator localhost routing.
- Drive access is explicitly granted by the user with the `drive.appdata` scope. The app uses only the app-private Drive folder. OAuth access tokens are held in memory for the selected operation; no client secret or credential file is committed.
- Backups are portable JSON and are not end-to-end encrypted by this application. Treat exported local/Drive backups as sensitive data. Restore validates format, size, relationships, and schema version before merging.
- `.env`, local databases, APKs/build outputs, and signing materials are excluded from version control.

## Deployment controls

Use HTTPS, a managed secret store, database backups, dependency updates, log redaction, and an owner-operated Android release signing key before production. Configure SMTP and Google Cloud OAuth consent, Drive API access, package ID, and SHA fingerprints externally. Password recovery is unavailable until SMTP settings are supplied.
