# Database migrations

Flyway runs versioned SQL when the backend starts. Hibernate then checks that the resulting schema matches the Java models.

- **V1** creates the tables for a fresh database.
- **V2** adds an optional category to notes. Existing notes get a null category. Older frontend requests can still create and edit notes.

## Existing databases

A database created by the old Hibernate setup needs an explicit Flyway baseline. Baselining at version 1 records that the original tables already exist. Flyway applies V2 when the new backend starts.

1. Before approving a live upgrade, take a PostgreSQL backup and verify it by restoring into a separate test database. Keep the running version and the verified backup available.
2. Take a schema-only dump of the restored copy with `pg_dump --schema-only --no-owner --no-privileges --schema=public`. Compare its tables, column types and nullability, ID defaults and sequences, keys, and constraints with V1. Constraint names can differ. Resolve any structural differences before baselining.
3. On the restored copy, use Flyway CLI 9.22.3 with `FLYWAY_URL`, `FLYWAY_USER`, and `FLYWAY_PASSWORD` set securely for that copy. The example assumes the app tables are in `public`. Run `flyway -schemas=public -baselineVersion=1 baseline`. This writes a version-1 entry to the history table.
4. Start the new backend against the copy. Check that Flyway applies V2, the backend starts, and old notes and tags still appear. Also create and edit a note.
5. After separate approval, repeat the reviewed baseline on the live database using its confirmed schema and credentials. Coordinate the release so the new app starts only after the baseline is recorded. A fresh database skips these baseline steps.

If Flyway reports a non-empty schema with no history table, confirm the connection and review the baseline before trying again. Automatic baselining is disabled. Hibernate validation runs after migration. The backup and schema comparison are important because baselining itself does not check whether the original tables match V1.

## Try a migration failure locally

1. Start the disposable PostgreSQL container from [Run the Notes App checks](TESTING.md).
2. Create `notes-backend/src/main/resources/db/migration/V999__demo_invalid.sql` and write `ALTER TABLE notes ADD COLUMN;`.
3. From `notes-backend`, run `mvn --batch-mode -Dtest=NotesMigrationTest#migratesEmptySchema test`. Expect Maven to fail and Flyway to name V999 and report a SQL syntax error.
4. Remove the temporary V999 file and run `mvn --batch-mode clean verify`. Expect four passing tests. Keep the demo file out of shared branches and releases.

## Make future changes safely

Add a nullable column first, fill in old rows separately, then tighten the schema once the data and app versions are ready. Check for missing values before adding `NOT NULL` and duplicates before adding a uniqueness rule. For a rename or incompatible type change, add a new column, copy and verify the values, switch the app, then remove the old column in a later release.

Treat applied migrations as history. If a migration fails, read the Flyway error and check the schema and migration history before retrying. An application rollback switches images. It leaves schema changes and stored data in place. Restoring a database is a separate operation and can lose writes made after the backup.
