#!/usr/bin/env bash
# AutoRepo: one repeatable build + test + smoke run.
# Used locally (Linux/macOS shell or Git Bash on Windows) and by .github/workflows/ci.yml.
#
#   bash scripts/ci.sh
#
# What it does:
#   1. records commit, OS, Java and Docker versions
#   2. starts the compose PostgreSQL 16 service and waits until it is healthy
#   3. (re)creates the disposable integration database autorepo_ci
#   4. ./mvnw -B clean verify   - unit tests + integration tests against PostgreSQL + jar
#   5. starts the built jar on SMOKE_PORT against autorepo_ci and checks two pages over HTTP
#   6. writes ci-logs/verify.log, ci-logs/smoke.log and ci-logs/summary.txt, exits non-zero on any failure
#
# Requirements: JDK 21 on PATH or in JAVA_HOME, Docker with the compose plugin, curl.
# No secret is stored here: the database password is read from the running compose container.
# Optional variables: SMOKE_PORT (default 18080), CI_LOG_DIR (default ci-logs).

set -u -o pipefail
cd "$(dirname "$0")/.."

LOG_DIR="${CI_LOG_DIR:-ci-logs}"
DB_CONTAINER="local_postgres"
IT_DB="autorepo_ci"
SMOKE_PORT="${SMOKE_PORT:-18080}"
SUMMARY="$LOG_DIR/summary.txt"
mkdir -p "$LOG_DIR"
: > "$SUMMARY"

say() { echo "$*" | tee -a "$SUMMARY"; }
JAVA_BIN="java"
if [ -n "${JAVA_HOME:-}" ]; then JAVA_BIN="$JAVA_HOME/bin/java"; fi

# --- 1. identity of the run ---------------------------------------------------
COMMIT="$(git rev-parse HEAD 2>/dev/null || echo unknown)"
DIRTY="clean"
if [ -n "$(git status --porcelain --untracked-files=no 2>/dev/null)" ]; then DIRTY="DIRTY (uncommitted changes)"; fi
JAVA_VERSION="$("$JAVA_BIN" -version 2>&1 | head -n 1)"
say "== AutoRepo CI run =="
say "date_utc:      $(date -u +%Y-%m-%dT%H:%M:%SZ)"
say "commit:        $COMMIT"
say "worktree:      $DIRTY"
say "os:            $(uname -srm)"
say "java:          $JAVA_VERSION"
say "docker:        $(docker --version 2>&1)"
case "$JAVA_VERSION" in
  *'"21'*) ;;
  *) say "WARNING:       declared runtime is Java 21 (pom.xml java.version); this run uses a different JDK" ;;
esac

# --- 2. PostgreSQL ------------------------------------------------------------
say "-- step: start PostgreSQL (docker compose up -d postgres)"
if ! docker compose up -d postgres >"$LOG_DIR/db.log" 2>&1; then
  say "RESULT: FAIL (could not start PostgreSQL, see $LOG_DIR/db.log)"; exit 1
fi
for _ in $(seq 1 30); do
  if docker exec "$DB_CONTAINER" pg_isready -U postgres >/dev/null 2>&1; then break; fi
  sleep 2
done
if ! docker exec "$DB_CONTAINER" pg_isready -U postgres >/dev/null 2>&1; then
  say "RESULT: FAIL (PostgreSQL not ready after 60 s)"; exit 1
fi
PG_VERSION="$(docker exec "$DB_CONTAINER" psql -U postgres -At -c 'show server_version' | tr -d '\r')"
say "postgres:      $PG_VERSION (image postgres:16, container $DB_CONTAINER)"

# --- 3. disposable integration database ---------------------------------------
say "-- step: recreate disposable database $IT_DB"
docker exec "$DB_CONTAINER" psql -U postgres -q -c "DROP DATABASE IF EXISTS $IT_DB WITH (FORCE);" >>"$LOG_DIR/db.log" 2>&1
if ! docker exec "$DB_CONTAINER" psql -U postgres -q -c "CREATE DATABASE $IT_DB;" >>"$LOG_DIR/db.log" 2>&1; then
  say "RESULT: FAIL (could not create $IT_DB, see $LOG_DIR/db.log)"; exit 1
fi
DB_PASSWORD="$(docker exec "$DB_CONTAINER" printenv POSTGRES_PASSWORD | tr -d '\r')"

export C08_DB_URL="jdbc:postgresql://localhost:5432/$IT_DB"
export C08_DB_DRIVER="org.postgresql.Driver"
export C08_DB_USER="postgres"
export C08_DB_PASSWORD="$DB_PASSWORD"
export C08_DB_DIALECT="org.hibernate.dialect.PostgreSQLDialect"

# --- 4. build + all tests -----------------------------------------------------
say "-- step: ./mvnw -B clean verify (log: $LOG_DIR/verify.log)"
./mvnw -B clean verify >"$LOG_DIR/verify.log" 2>&1
VERIFY_EXIT=$?
say "verify_exit:   $VERIFY_EXIT"
say "tests_by_class:"
grep -E 'Tests run:.* -- in ' "$LOG_DIR/verify.log" | sed -E 's/^\[[A-Z]+\] +/  /' | tee -a "$SUMMARY"
say "tests_total:   $(grep -E '^\[(INFO|WARNING|ERROR)\] Tests run: [0-9]+, Failures' "$LOG_DIR/verify.log" | tail -n 1 | sed -E 's/^\[[A-Z]+\] +//')"
if [ "$VERIFY_EXIT" -ne 0 ]; then
  say "RESULT: FAIL (build or tests failed, see $LOG_DIR/verify.log)"; exit "$VERIFY_EXIT"
fi

# --- 5. artifact identity -----------------------------------------------------
JAR="$(ls target/autorepo-*.jar 2>/dev/null | head -n 1)"
if [ -z "$JAR" ]; then say "RESULT: FAIL (no jar in target/)"; exit 1; fi
say "artifact:      $JAR ($(wc -c <"$JAR" | tr -d ' ') bytes)"
say "sha256:        $(sha256sum "$JAR" | cut -d ' ' -f 1)"

# --- 6. smoke: run the built jar and call it over HTTP -------------------------
say "-- step: smoke (java -jar $JAR, port $SMOKE_PORT, database $IT_DB, profile local)"
"$JAVA_BIN" -jar "$JAR" \
  --server.port="$SMOKE_PORT" \
  --spring.profiles.active=local \
  --spring.datasource.url="jdbc:postgresql://localhost:5432/$IT_DB" \
  --spring.datasource.username=postgres \
  --spring.datasource.password="$DB_PASSWORD" >"$LOG_DIR/smoke.log" 2>&1 &
APP_PID=$!
stop_app() { kill "$APP_PID" >/dev/null 2>&1; wait "$APP_PID" 2>/dev/null; }
trap stop_app EXIT

http_code() { curl -s -o /dev/null -w '%{http_code}' --max-time 10 "http://localhost:$SMOKE_PORT$1" 2>/dev/null; }
UP="no"
for _ in $(seq 1 60); do
  if ! kill -0 "$APP_PID" 2>/dev/null; then break; fi
  if [ "$(http_code /vehicles)" = "200" ]; then UP="yes"; break; fi
  sleep 2
done
VEHICLES_CODE="$(http_code /vehicles)"
RESERVATIONS_CODE="$(http_code /reservations)"
SEEDED="$(docker exec "$DB_CONTAINER" psql -U postgres -d "$IT_DB" -At -c 'select count(*) from reservations' 2>/dev/null | tr -d '\r')"
say "smoke_started: $UP"
say "smoke_http:    GET /vehicles -> $VEHICLES_CODE, GET /reservations -> $RESERVATIONS_CODE"
say "smoke_db:      reservations rows written by the running app (seed) = ${SEEDED:-unknown}"
stop_app
trap - EXIT

if [ "$VEHICLES_CODE" != "200" ] || [ "$RESERVATIONS_CODE" != "200" ]; then
  say "RESULT: FAIL (smoke check failed, see $LOG_DIR/smoke.log)"; exit 1
fi
say "RESULT: PASS"
