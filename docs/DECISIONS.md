# Decisions

- Use SQLAlchemy 2 with PostgreSQL-compatible schema and SQLite for local development/tests.
- Use UUID strings for entity IDs; use `NUMERIC(14,2)` / `Decimal` for monetary values.
- Use Argon2 password hashes, short-lived access JWTs, rotating refresh tokens, and hashed/scoped personal API tokens.
- Put ownership predicates in API queries and validate category/account references against the authenticated owner.
- Keep transaction deletions as tombstones for replication; archive categories/accounts to preserve references.
- Make Room the Android display source of truth and run sync through WorkManager with idempotency IDs and version conflicts.
- Store Android API credentials encrypted with Android Keystore; use Google Identity's Android authorization flow for Drive, with the narrow app-data scope and no embedded client secret.
- Restore is a validated merge and requires user confirmation; preserve local pending edits.
- Bootstrap administrators explicitly through `scripts/create_admin.py`; never expose admin registration publicly.
- Local daily backup remains available without an account; Drive backup is optional and user initiated.
