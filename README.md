# Vehicle Reservation System

**Team Name:** AutaRepo

**Members:**

- Adam Murcko
- Radim Pukalík
- Zuzka Plaskova

## Technology Stack

- **Runtime:** Java 21 (LTS)
- **Framework:** Spring Boot 4.1.1 (parent POM; earlier docs said 3.x)
  - `spring-boot-starter-web` (Spring MVC controllers & view resolution)
  - `spring-boot-starter-thymeleaf` (Server-side rendered HTML UI)
  - `spring-boot-starter-data-jpa` (Hibernate ORM & automated repositories)
  - `spring-boot-starter-validation` (Jakarta Bean Validation)
  - `postgresql` runtime driver
- **Frontend UI & Styling:**
  - **Template Engine:** Thymeleaf
  - **CSS Framework:** Tailwind CSS (via CDN)
  - **Component Library:** DaisyUI (via CDN, semantic utility classes `btn`, `table`, `card`, `alert`, `badge`)
  - **Theme Preset:** DaisyUI built-in theme (e.g., `dim` or `nord` declared via `data-theme`)
- **Database:** PostgreSQL 16 (executed via Docker Compose)
- **Database Management:** pgAdmin 4 (executed via Docker Compose)
- **Testing:** JUnit 5 + Spring Boot Starter Test
- **Build Tool:** Maven
- **Architectural Style:** Monolithic Server-Side Rendered (SSR) Web App (No detached REST API)
- **Design Pattern:** Package-by-Feature with strict Layered Separation (`Controller` → `Service` → `Repository` → `Database`)

---

## CP1 Walking Skeleton

- **POST `/reservations`**
  - Validate input & constraints (advance window $\ge$ 2 hours, max duration $\le$ 14 days, no overlapping bookings for the vehicle).
  - Persist reservation to PostgreSQL (`state = CONFIRMED`).
  - Redirect to `/reservations` with a flash success message showing the reservation ID (HTTP 302/303).
  - Automated check: `ReservationPersistenceSpikeTest` executes via `@SpringBootTest` asserting saved entities, relational mapping, and timestamp integrity.

---

# Quick Start

Choose between running the application locally with your own Java SDK or running the entire environment inside Docker containers.

> **Tip:** Open the integrated terminal in IntelliJ with `Alt + F12`.

---

## Shared Access & Credentials

| Service        | Address                                                          | Credentials                     |
| :------------- | :--------------------------------------------------------------- | :------------------------------ |
| **Web App**    | [http://localhost:8080/vehicles](http://localhost:8080/vehicles) | —                               |
| **pgAdmin 4**  | [http://localhost:5050](http://localhost:5050)                   | `admin@autorepo.com` / `admin`  |
| **PostgreSQL** | `localhost:5432` (`autorepodb`)                                  | `postgres` / `mysecretpassword` |

---

## Option 1: Local Development

Best for active coding with IDE integration, instant reloading, and debugging.

**Prerequisites:** Java 21, Docker

1. **Start database and tools:**

   ```bash
   docker compose up -d postgres pgadmin
   ```

2. **(Optional) Run persistence test:**

   ```bash
   ./mvnw test -Dtest=ReservationPersistenceSpikeTest
   ```

3. **Start the application:**

   ```bash
   ./mvnw spring-boot:run
   ```

   _The `local` profile seeds sample users, vehicles, and reservations automatically on boot._

---

## Option 2: Full Docker (Zero Java Setup)

Best for quick onboarding, demos, or teammates without a local Java/Maven toolchain.

**Prerequisites:** Docker & Docker Compose

1. **Build and start the complete stack:**

   ```bash
   docker compose up -d --build
   ```

2. **Stream application logs:**

   ```bash
   docker compose logs -f app
   ```

   _(Press `Ctrl + C` to stop following logs; containers remain running.)_

3. **Rebuild after making code changes:**

   ```bash
   docker compose up -d --build app
   ```

---

# Build, test and run from a clean checkout

This is the one supported, repeatable procedure. It needs no personal files, no `.env` and no IDE.
The same script runs in GitHub Actions (`.github/workflows/ci.yml`) on every push and pull request.

## Prerequisites

| Tool | Version used by the team | Check |
| :--- | :--- | :--- |
| Git | any recent | `git --version` |
| JDK | **21** (declared in `pom.xml`). Point `JAVA_HOME` at it | `java -version` |
| Docker with the compose plugin | Docker 27 | `docker compose version` |
| Bash + curl | Linux/macOS shell, or **Git Bash** on Windows (installed with Git for Windows) | `bash --version` |

Maven is **not** needed: `./mvnw` downloads Maven 3.9.16 (pinned in `.mvn/wrapper/maven-wrapper.properties`).
Free TCP ports: `5432` (PostgreSQL), `18080` (smoke check), `8080` (running the app yourself).

## Configuration

| Name | Secret? | Purpose | Default |
| :--- | :--- | :--- | :--- |
| `C08_DB_URL`, `C08_DB_DRIVER`, `C08_DB_USER`, `C08_DB_DIALECT` | no | Point the committed-state integration tests (`ReservationC08BaselineIntegrationTest`, `ReservationCr08CancellationCutoffIntegrationTest`) at a **disposable** PostgreSQL database. Unset = in-memory H2 | set by `scripts/ci.sh` to database `autorepo_ci` |
| `C08_DB_PASSWORD` | **yes** | Password for that database | read by `scripts/ci.sh` from the running compose container; never written to a log |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` | no | Database of the running application | `application.yml`: `localhost:5432/autorepodb`, user `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | **yes** | Password of the running application's database | local development default from `docker-compose.yml`; replace it anywhere outside a developer machine |
| `SPRING_PROFILES_ACTIVE` | no | `local` seeds sample users, vehicles and reservations into an empty database | none (`local` for `spring-boot:run`) |
| `SMOKE_PORT`, `CI_LOG_DIR` | no | Port and log directory of `scripts/ci.sh` | `18080`, `ci-logs` |

Schema: there are no versioned migrations. Hibernate creates the schema from the JPA entities (`ddl-auto: update` for the application, `create-drop` for the tests).

## 1. Get the exact version

```bash
git clone https://github.com/Zephy-X/AutaRepo.git
cd AutaRepo
git checkout <tag-or-commit>      # for example the release candidate named in the C09 record below
```

## 2. Build, test and smoke-check in one command

```bash
bash scripts/ci.sh
```

The script starts the compose PostgreSQL 16 service, recreates the disposable database `autorepo_ci`, runs `./mvnw -B clean verify` (unit tests, integration tests against PostgreSQL, jar), starts the built jar on port 18080 and requests `/vehicles` and `/reservations`.
Expected last line: `RESULT: PASS`, exit code `0`. `ci-logs/summary.txt` lists the commit, the runtime, every test class with its counts, the jar name and its SHA-256. Full logs: `ci-logs/verify.log`, `ci-logs/smoke.log`.

It only touches the database `autorepo_ci` and (through the rolled-back `ReservationPersistenceSpikeTest`) `autorepodb`.

<details>
<summary>The same steps by hand (for example in PowerShell without Bash)</summary>

```powershell
docker compose up -d postgres
docker exec local_postgres psql -U postgres -c "DROP DATABASE IF EXISTS autorepo_ci WITH (FORCE);"
docker exec local_postgres psql -U postgres -c "CREATE DATABASE autorepo_ci;"
$env:C08_DB_URL = "jdbc:postgresql://localhost:5432/autorepo_ci"
$env:C08_DB_DRIVER = "org.postgresql.Driver"
$env:C08_DB_USER = "postgres"
$env:C08_DB_PASSWORD = docker exec local_postgres printenv POSTGRES_PASSWORD
$env:C08_DB_DIALECT = "org.hibernate.dialect.PostgreSQLDialect"
./mvnw.cmd -B clean verify
```

</details>

## 3. Run the application

```bash
docker compose up -d postgres
java -jar target/autorepo-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
# or, without building the jar first:  ./mvnw spring-boot:run
```

Smoke check: `curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/reservations` prints `200`.

## 4. See the CR-08 cancellation cut-off in the UI

The seeded confirmed reservation starts in three days, so nothing is inside the 2-hour cut-off after a fresh start. To demonstrate it on your **local** database, move a confirmed reservation close to now (direct SQL is an operator-only action; the application itself never creates such a row):

```bash
docker exec local_postgres psql -U postgres -d autorepodb -c "update reservations set start_time = (now() at time zone 'utc') + interval '1 hour', end_time = (now() at time zone 'utc') + interval '5 hours' where state = 'CONFIRMED';"
```

Reload `http://localhost:8080/reservations`: the Cancel button of that row is disabled. Sending the request anyway is rejected and the row stays `CONFIRMED`:

```bash
curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/reservations/<id>/cancel     # 302, then the page shows the cut-off message
```

---

## Teardown & Reset

Stop all running containers and erase the database volume to start fresh:

```bash
docker compose down -v
```
