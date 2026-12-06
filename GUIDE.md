# ShareWise: PostgreSQL + Docker + CI/CD

Copy these files into your ShareWise repository, keeping the same paths (do not replace the `.git` folder).

| File | Purpose |
|---|---|
| `backend/pom.xml` | Adds the PostgreSQL driver (only H2 was previously included). |
| `backend/src/main/resources/application-postgres.properties` | Spring `postgres` profile. |
| `backend/Dockerfile`, `backend/.dockerignore` | Backend image (multi-stage build, Java 21). |
| `frontend/Dockerfile`, `frontend/.dockerignore` | Frontend image (multi-stage build, Node 22). |
| `frontend/next.config.ts` | Adds `output: "standalone"` (lightweight Docker image). |
| `docker-compose.yml` | PostgreSQL + backend + frontend. |
| `.github/workflows/ci-cd.yml` | Pipeline: tests, build, and push images to GHCR. |

---

## Part 1: Connect ShareWise to your local PostgreSQL database

The backend already reads `SHAREWISE_DB_URL`, `SHAREWISE_DB_USER`, and `SHAREWISE_DB_PASSWORD`. The driver was missing; it has now been added. Hibernate automatically creates the tables (`ddl-auto=update`), so you only need to create an empty database.

### 1. Create the database in pgAdmin

1. In the Object Explorer, expand **Servers**. If pgAdmin asks for a password, enter the password you chose when installing PostgreSQL (username: `postgres`).
2. Right-click **Databases → Create → Database…**, enter the name `sharewise`, then click **Save**.

### 2. Run the backend with the postgres profile (PowerShell)

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = "postgres"
$env:SHAREWISE_DB_PASSWORD  = "YOUR_POSTGRES_PASSWORD"
.\mvnw.cmd spring-boot:run
```

Default profile settings: `jdbc:postgresql://localhost:5432/sharewise`, username `postgres`. To change them, use `$env:SHAREWISE_DB_URL` and `$env:SHAREWISE_DB_USER`.

### 3. Verify the connection

- In the logs: look for `HikariPool-1 - Added connection ... PostgreSQL` and some `create table ...` statements on the first launch.
- In pgAdmin: go to `sharewise → Schemas → public → Tables` (right-click → Refresh). You should see `identity_account`, `groups_group`, `expenses`, `settlements`, etc.
- Frontend: run `cd frontend`, `npm install`, `npm run dev`, then open http://localhost:3000.

### Common problems

- `password authentication failed`: incorrect password in `SHAREWISE_DB_PASSWORD`.
- `database "sharewise" does not exist`: Step 1 has not been completed.
- `Connection refused`: the PostgreSQL service is not running (Windows Services → `postgresql-x64-xx`) or the port is not 5432.
- Existing data (H2, `backend/data` file) is not copied over: the PostgreSQL database starts empty, so you need to create a new account.

---

## Part 2: Exercise 6 – Docker and Docker Compose

```powershell
docker compose up --build
```

Then open http://localhost:3000 (frontend) and http://localhost:8080/api/health (backend).

In `docker-compose.yml`:

- `db`: `postgres:17-alpine` image, `pgdata` volume (data is preserved after `docker compose down`), and `pg_isready` health check.
- `backend`: waits until `db` is ready; connects to `jdbc:postgresql://db:5432/sharewise` (inside the Compose network, use the **service name**, not `localhost`).
- `frontend`: `BACKEND_URL=http://backend:8080` (the Next.js BFF calls the backend from the server side).
- Database host port: **5433**, to avoid conflicting with your Windows PostgreSQL instance on 5432. You can also connect pgAdmin to it (host `localhost`, port `5433`, user/database `sharewise`).

Commands required by the exercise, one at a time:

```powershell
docker build -t sharewise-backend  ./backend
docker build -t sharewise-frontend ./frontend
docker images
docker compose up -d
docker compose ps
docker compose logs -f backend
docker compose down        # use -v to also delete the database
```

Database password: set `$env:DB_PASSWORD = "another"` before running `docker compose up` (default: `sharewise`).

---

## Part 3: Exercise 7 – CI/CD pipeline (GitHub Actions)

File: `.github/workflows/ci-cd.yml`. Your repository is hosted on GitHub, so the natural registry is **GHCR**.

1. **Backend**: Java 21, `./mvnw verify` (build + tests, which use H2 in memory, so PostgreSQL is not needed in CI).
2. **Frontend**: Node 22, `npm ci`, `npm run lint`, `npm run build`.
3. **Docker** (only on a push to `main`, never on a pull request): builds both images and pushes them to `ghcr.io/<owner>/<repo>-backend` and `ghcr.io/<owner>/<repo>-frontend`, with `latest` and `sha-xxxxxxx` tags.

GitHub setup: nothing is required for pushing images (`GITHUB_TOKEN` is sufficient). If the push fails with a 403 error: **Settings → Actions → General → Workflow permissions → Read and write**.

To use the published images, in `docker-compose.yml` replace `build: ./backend` with `image: ghcr.io/<owner>/<repo>-backend:latest` (and do the same for the frontend).

---

## What was verified, and what was not

Verified: TypeScript type-checking (`tsc --noEmit`) and `eslint` on the frontend (0 errors, 3 existing warnings about `window.location.assign`); JPA mapping compatibility with PostgreSQL (no H2-specific types and no reserved words used as column names).

**Not executed** (no Docker, Maven Central, or network access in my environment): `mvn package`, `docker build`, `docker compose up`, `next build`, and the GitHub workflow. The first run on your machine is the actual test. If a step fails, send me the exact error message and I will fix the relevant file.

## Exercises 8 to 10

Your backend is already divided into modules (`identity`, `groups`, `expenses`, `balances`), with ports/adapters and domain events. This is a good starting point for “extracting services and communicating through messages”. Once you have chosen which module to extract (Balances is the natural candidate), I can prepare the service decomposition.
