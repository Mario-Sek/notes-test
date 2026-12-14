# Run the Notes App checks

Use Java 17, Maven, Node 20, npm, and Docker. Run the commands below from the repository root in PowerShell.

## Backend

Start a disposable PostgreSQL 15 container. It uses port 5433 on your computer so the usual PostgreSQL port, 5432, can stay in use. These credentials are for the test database.

```powershell
docker run --rm -d --name notes-ci-db-5433 -p 127.0.0.1:5433:5432 --tmpfs /var/lib/postgresql/data -e POSTGRES_DB=notes_ci -e POSTGRES_USER=notes_ci -e POSTGRES_PASSWORD=notes_ci postgres:15
docker exec notes-ci-db-5433 pg_isready -h 127.0.0.1 -U notes_ci -d notes_ci
```

Repeat the second command until it says `accepting connections`. The API test recreates its tables in `notes_ci`, so keep this database dedicated to tests.

```powershell
Push-Location notes-backend
mvn --batch-mode clean verify
Pop-Location
docker stop notes-ci-db-5433
```

Expect Maven to report four passing Java tests and `BUILD SUCCESS`. The unit test checks tag reuse. The API test exercises note CRUD, search, and tag filtering using PostgreSQL. The two migration cases cover a fresh schema and a populated schema made using the old Hibernate layout. See [Database migrations](DATABASE_MIGRATIONS.md) for the upgrade and demo steps.

IntelliJ shows a sentence for each Java test in its Run panel. To quiet the Byte Buddy and class-sharing warnings in a local JUnit run, open **Run → Edit Configurations → Modify options → Add VM options** and enter `-XX:+EnableDynamicAgentLoading -Xshare:off` for that test configuration.

## Frontend

```powershell
Push-Location notes-frontend
npm ci
$env:VITE_API_URL = '/api'
npm test
npm run build
Pop-Location
```

Expect one passing test for the search request and a successful Vite build. The frontend test uses a simulated HTTP transport. Browser and proxy behavior require a separate check.

## GitHub Actions

Open a pull request targeting `master` when you are ready to check CI. Look for successful `backend` and `frontend` jobs and skipped publishing and deployment jobs. A push to `master` also runs the checks. Releasing requires manually running the workflow on `master`, and both checks must pass before images can be published.
