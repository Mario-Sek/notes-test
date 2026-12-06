# Notes App — Graduation CI/CD hardening brief for Codex

## Goal and context

I am preparing a graduation presentation. I already have a functioning Notes App with a React/Vite frontend, Spring Boot backend, PostgreSQL database, Docker Compose deployment to an AWS EC2 Ubuntu server, Docker Hub images, GitHub Actions CI/CD, and Caddy HTTPS with a DuckDNS domain. The project is **not** being rewritten. Improve the existing repository so that I can demonstrate realistic failures and how the pipeline detects, prevents, or recovers from them.

I want you (Codex) to **inspect the actual repository first** and adapt everything below to the code that exists. Do not assume a file, class, URL, endpoint, Docker tag, or schema exists without checking. Do not blindly apply old patches or overwrite useful code. The existing frontend, backend, deployment and database data must be preserved.

The repository has historically used folders such as `notes-backend/`, `notes-frontend/`, `deploy/`, and `.github/workflows/`. Production has used a Compose file under `/opt/notes-app/` on EC2, an EC2-only `.env` with `DB_PASSWORD`, `PUBLIC_ORIGIN`, and `IMAGE_TAG`, and immutable backend/frontend tags of the form `sha-<git commit>`. Verify the actual names and paths. The existing site has used `https://mynotess.duckdns.org`; confirm the routing from source rather than hardcoding it unnecessarily. Never put passwords, SSH private keys, tokens or secrets in source files or documentation.

## Safety and working rules

1. Work **only on the Git branch `graduation-hardening`** (or the separate branch/worktree I selected). Never modify `master`/`main` directly.
2. Begin with a read-only repository audit: architecture, current workflow, test setup, Docker Compose, JPA entities, DB initialization, Caddy/Nginx routes, existing environment variables, and any migration framework already present.
3. Before editing, present a short implementation plan divided into phases. Tell me what will change, how to test it, and which operations require manual approval. Wait for my approval to implement the first phase.
4. After approval, implement **one phase at a time**, explain in plain English what changed, run the relevant tests, and report exact results. If a command cannot run locally, say so; never claim unexecuted tests passed.
5. Add **useful explanatory comments** in Java, YAML, SQL and shell scripts, particularly around non-obvious safety behavior. Explain why a step exists, not every trivial syntax element. Add a beginner-friendly graduation guide with commands and expected results.
6. Do not deploy to EC2, push to remote GitHub, change GitHub secrets, run destructive SQL, delete Docker volumes, restore backups, or alter live infrastructure without my separate explicit approval.
7. Avoid breaking existing frontend/API contracts. Prefer additive, backward-compatible database changes. Never treat application-image rollback as a database rollback.
8. Preserve Git history and existing data. Use `git diff` to review changes. Do not commit unless I explicitly approve.

## Phase 1 — Baseline audit and tests

- Identify actual build commands and Java/Node versions.
- Ensure CI runs real Java compilation, unit tests, and appropriate backend integration tests (rather than skipping tests). Include a real PostgreSQL test environment (Testcontainers or a CI PostgreSQL service, whichever fits the repository) to verify JPA mappings, repositories, and representative CRUD/API behavior.
- Build and test the React frontend and check for build-time failures. Add a focused frontend test if feasible; clearly distinguish build checks from browser end-to-end tests.
- Arrange pull-request CI to run checks without deploying; keep deployment restricted to approved `master`/`main` changes.
- Keep CI fast enough for a college project; document commands to reproduce checks locally.

## Phase 2 — Safe database migrations with Flyway

- Inspect current PostgreSQL schema and Hibernate settings. The project previously used `spring.jpa.hibernate.ddl-auto=update`, but verify current state.
- Introduce Flyway versioned SQL migrations and change Hibernate to `validate` **only when the schema and migrations are consistent**.
- Handle two distinct cases: (a) a fresh empty database, and (b) an existing populated production database originally created by Hibernate. Create an explicit, reviewed baselining plan for the latter; **do not automatically baseline production without approval and a verified backup**.
- Use a small backward-compatible example such as adding a nullable `category` field to notes, only after confirming actual entity/schema names and updating Java/API mappings as needed.
- Test migrations on a fresh database and on a representative populated legacy schema with existing records and nulls. Include an intentionally invalid migration as a **documented demo procedure**, not committed as permanent broken code.
- Document safe expand/backfill/contract migrations, uniqueness and NOT NULL constraints, renames, incompatible types, migration failures, and why database restore is separate from app rollback.
- Include Flyway PostgreSQL-specific dependency if required by the chosen Flyway version.

## Phase 3 — Health checks and deployment validation

- Add Spring Boot Actuator (or equivalent) with a narrowly exposed health/readiness endpoint that includes DB connectivity. Verify the correct `/api` path through actual Spring context path, Nginx and Caddy routing.
- Add Docker health checks for backend and PostgreSQL. Ensure the health-check command uses tools actually present in the final container image, or use a suitable alternative.
- Make deployment wait for readiness and perform a real HTTP smoke test of the notes API (not just a container-running check). Handle startup timeouts, non-2xx responses, and logs on failure.
- Ensure health checks do not expose sensitive actuator endpoints publicly.
- Verify image tags refer to the exact commit built and published; don't deploy `latest` as a rollback reference.

## Phase 4 — Backup, release tracking, and safe rollback

- Implement a **pre-deployment PostgreSQL backup** using `pg_dump` with verification that output is nonempty, a sensible location, and instructions to copy it off EC2 and test restoring it to a separate DB. Do not delete production data or automatically restore an old DB.
- Track the previous **verified working image tag** and deploy the new immutable SHA tag. If startup or smoke checks fail, attempt an **application-only** rollback to the previous working tag and verify the rollback with the same checks.
- Avoid falsely marking a release successful before smoke tests pass. If rollback fails, fail visibly and provide clear operator instructions.
- Explicitly document that application rollback may not work after incompatible/destructive DB migrations; prefer backward-compatible changes. Explain that on a single EC2 instance, `docker compose up -d` may still cause brief downtime (this is not zero-downtime deployment).
- Keep credentials in GitHub Actions secrets / EC2 `.env`, verify SSH host identity via known_hosts, and don't weaken server security for convenience.
- Ensure Caddyfile/Compose synchronization and HTTPS routing are correct if these files are managed in GitHub.

## Phase 5 — Graduation demonstration and documentation

Create `docs/GRADUATION_DEMO.md` (or similar) with step-by-step, beginner-friendly, **repeatable and reversible** demonstrations. Each scenario must include: files to edit, exact small change, where the failure is detected, expected GitHub Actions/Docker/API output, how to undo it, and whether production data is at risk.

Cover at least:

1. Java syntax error — compile fails; no deployment.
2. Wrong Java business logic that compiles — unit test fails.
3. Bad repository query / missing DB column — integration test or API smoke test catches it.
4. Valid additive nullable column — migration succeeds and old notes persist.
5. Bad `NOT NULL` constraint on populated DB — populated-database migration test fails.
6. Invalid SQL migration — Flyway rejects it before release when tested.
7. Backend startup failure — readiness fails and app rollback is attempted.
8. Backend returns HTTP 500 while health is UP — smoke test fails and rollback is attempted.
9. Wrong DB password / unavailable PostgreSQL — connection/readiness failure, not solved by image rollback alone.
10. Frontend build error — CI blocks deployment.
11. Frontend/backend API contract mismatch — integration or browser test; explain gaps.
12. Missing image / invalid image tag — preflight fails.
13. SSH/IP/known_hosts failure — deployment stops without changing running containers.
14. Reverse proxy, Caddy, DNS or TLS issue — public endpoint check and operational diagnosis.
15. Data persistence across container recreation — volume preserves notes.
16. Backup and restore drill **on a separate test database**, with explicit approval before touching live data.
17. Resource exhaustion or EC2 outage — monitoring/manual recovery limitations.
18. Destructive schema migration / incompatible rollback — explain why app-only rollback cannot repair DB and how expand-and-contract prevents it.

Include a concise failure matrix showing CI phase, detection mechanism, response and residual risk. Include architecture/pipeline diagrams in Mermaid if useful, a 5–10 minute live-demo script, commands for local tests and EC2 inspection, and a short section on limitations: no pipeline catches all bugs; staging vs production; data backups, disaster recovery, and zero-downtime require further infrastructure.

## Completion criteria

- Existing Notes App features continue working.
- Pull-request checks run backend tests, PostgreSQL migration tests, and frontend build.
- Production workflow has an explicit safety gate and real readiness/API smoke checks.
- Database schema management is versioned and existing-data migration is addressed explicitly.
- A failing new release can attempt app-only rollback to a verified immutable image tag, with limits documented.
- Clear, educational code comments and complete graduation demo documentation exist.
- Every claimed verification result includes the exact command and observed result; clearly list any unverified steps.
- Provide a final changed-file list and simple next steps, and **wait for my approval before pushing or deploying**.

## First instruction

**Start with a read-only audit and phased plan. Do not modify any files until I approve the plan.**
