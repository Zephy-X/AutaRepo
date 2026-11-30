#!/usr/bin/env bash
# C10 trials against the disposable stack (stack.sh up). Prints expected result, actual response, state and logs.
source "$(dirname "$0")/http.sh"
logs() { docker logs --since "$1" c10_app 2>&1 | cut -c1-260; echo "(end of logs)"; }
now() { date -u +%FT%TZ; }

echo "== commit under test: $1"

echo; echo "== T1 successful confirmation"
echo "expected: draft created, confirm -> 'Reservation confirmed', DB state CONFIRMED, 09:00-11:00 UTC"
T=$(now); sleep 1
create 3 2026-12-16 10 12
A=$(sql "select max(id) from reservations")
post /reservations/$A/confirm
echo "db: $(sql "select id, state, start_time, end_time, approved_at is not null from reservations where id=$A")"
logs "$T"

echo; echo "== T2 overlapping confirmation"
echo "expected: draft created, confirm -> conflict message, new row stays DRAFT, #$A stays CONFIRMED, 1 blocking row"
T=$(now); sleep 1
create 3 2026-12-16 11 13
B=$(sql "select max(id) from reservations")
post /reservations/$B/confirm
echo "db: $(sql "select string_agg(id || '=' || state, ', ' order by id) from reservations where id in ($A, $B)")"
echo "db: blocking rows on vehicle 3 overlapping [10:00, 12:00) UTC: $(sql "select count(*) from reservations where vehicle_id=3 and state in ('CONFIRMED','PENDING_APPROVAL') and start_time < '2026-12-16 12:00' and end_time > '2026-12-16 10:00'")"
logs "$T"

echo; echo "== T3 database unavailable"
echo "expected: write fails with an error page (HTTP 500), no row written, app keeps running, works after DB restart"
BEFORE=$(sql "select count(*) from reservations")
T=$(now); sleep 1
echo "db stop: $(now)"; docker stop c10_postgres >/dev/null
echo "attempt: $(now)"
curl -s -m 90 -b "$JAR" -o "${C10_WORK:-${TMPDIR:-/tmp}}/c10-t3.html" -w "POST /reservations -> %{http_code} (%{time_total} s)\n" -X POST "$BASE/reservations" \
  --data "vehicleId=3&userId=1&startDate=2026-12-18&startHour=10&endDate=2026-12-18&endHour=12"
grep -o "<title>[^<]*</title>" "${C10_WORK:-${TMPDIR:-/tmp}}/c10-t3.html"
echo "app container: $(docker inspect -f '{{.State.Status}}' c10_app)"
echo "db start: $(now)"; docker start c10_postgres >/dev/null
until docker exec c10_postgres pg_isready -U postgres -d autorepo_c10 >/dev/null 2>&1; do sleep 1; done
echo "db ready: $(now)"
echo "db: rows before $BEFORE, after $(sql "select count(*) from reservations"), rows for 18.12.: $(sql "select count(*) from reservations where start_time::date = '2026-12-18'") (checked, not retried)"
curl -s -m 60 -b "$JAR" -o /dev/null -w "GET /reservations -> %{http_code} (%{time_total} s)\n" "$BASE/reservations"
create 3 2026-12-18 10 12
C=$(sql "select max(id) from reservations")
post /reservations/$C/confirm
echo "db: $(sql "select id, state from reservations where id=$C")"
logs "$T"

echo; echo "== T4 application restart"
echo "expected: graceful stop and start, seeding skipped, #$A and #$C still CONFIRMED, cancelling draft #$B works"
echo "db before: $(sql "select string_agg(id || '=' || state, ', ' order by id) from reservations")"
T=$(now); sleep 1
echo "app stop: $(now)"; docker stop c10_app >/dev/null
echo "exit code: $(docker inspect -f '{{.State.ExitCode}}' c10_app)"
curl -s -m 5 -o /dev/null -w "while stopped: GET -> %{http_code}\n" "$BASE/reservations"
echo "app start: $(now)"; docker start c10_app >/dev/null
for _ in $(seq 1 60); do curl -s -m 5 -o /dev/null "http://127.0.0.1:18090/reservations" && break; sleep 1; done
echo "responding: $(now)"
echo "db after: $(sql "select string_agg(id || '=' || state, ', ' order by id) from reservations")"
post /reservations/$B/cancel
echo "db: $(sql "select id, state from reservations where id=$B")"
logs "$T" | grep -E "GracefulShutdown|HikariPool-1 - (Shutdown|Start)|Starting AutoRepoApplication|Started AutoRepoApplication|DataInitializer|NOTIFICATION|ERROR|WARN"
