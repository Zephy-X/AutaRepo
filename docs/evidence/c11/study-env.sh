#!/usr/bin/env bash
# C11/C12 validation study environment. TEAM ONLY - never show this file or its output to a participant.
#
# Disposable stack, separate from the development database: own Docker network, own PostgreSQL 16
# container, the built jar in an app container, profile `local` (seed data inserted at start-up).
#
#   study-env.sh up                      build nothing; start a fresh stack from target/*.jar (seed = "now")
#   study-env.sh reset                   down + up: back to the seed state (between participants / methods)
#   study-env.sh readback                authoritative state: every reservation with vehicle, user id, Prague + UTC times
#   study-env.sh blocking PLATE FROM TO  blocking rows (CONFIRMED / PENDING_APPROVAL) of a vehicle overlapping [FROM, TO)
#                                        FROM/TO in Europe/Prague local time, e.g. "2026-12-10 08:00"
#   study-env.sh availability VEHICLE_ID DATE FROM_H TO_H
#                                        product answer of OP-02 over HTTP (same-day interval, Prague time)
#   study-env.sh down                    remove the stack
#
# Participant URL: http://localhost:18091/reservations
set -euo pipefail
export MSYS_NO_PATHCONV=1
ROOT="$(cd "$(dirname "$0")/../../.." && pwd)"
WORK="${C11_WORK:-$ROOT/target/c11}"
NET=c11net DB=c11_postgres APP=c11_app PORT=18091
BASE="http://localhost:$PORT"

sql() { docker exec "$DB" psql -U postgres -d autorepo_c11 -P pager=off -c "$1"; }

up() {
  local jar
  jar="$(ls "$ROOT"/target/autorepo-*.jar 2>/dev/null | grep -v original | head -n1 || true)"
  [ -n "$jar" ] || { echo "no jar in target/ - run ./mvnw -B clean verify first"; exit 1; }
  mkdir -p "$WORK"
  cp "$jar" "$WORK/app.jar"
  local dir; dir="$(cd "$WORK" && pwd -W 2>/dev/null || pwd)"
  docker network create "$NET" >/dev/null
  PW="$(head -c 18 /dev/urandom | base64 | tr -dc 'A-Za-z0-9')"
  docker run -d --name "$DB" --network "$NET" \
    -e POSTGRES_DB=autorepo_c11 -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD="$PW" postgres:16 >/dev/null
  until docker exec "$DB" pg_isready -U postgres -d autorepo_c11 >/dev/null 2>&1; do sleep 1; done
  docker run -d --name "$APP" --network "$NET" -p "$PORT:8080" -v "$dir/app.jar:/c11/app.jar:ro" \
    -e SPRING_PROFILES_ACTIVE=local \
    -e SPRING_DATASOURCE_URL="jdbc:postgresql://$DB:5432/autorepo_c11" \
    -e SPRING_DATASOURCE_USERNAME=postgres -e SPRING_DATASOURCE_PASSWORD="$PW" \
    -e SPRING_JPA_PROPERTIES_HIBERNATE_SHOW_SQL=false \
    --entrypoint java autarepo-app:latest -jar /c11/app.jar >/dev/null
  for _ in $(seq 1 90); do
    if curl -s -m 5 "$BASE/reservations" >/dev/null; then
      echo "stack up: $BASE/reservations (jar sha256 $(sha256sum "$WORK/app.jar" | cut -c1-16)...)"
      return 0
    fi
    sleep 1
  done
  echo "app did not start"; docker logs --tail 40 "$APP"; exit 1
}

down() {
  docker rm -f "$APP" "$DB" >/dev/null 2>&1 || true
  docker network rm "$NET" >/dev/null 2>&1 || true
  echo "stack removed"
}

case "${1:-}" in
  up) up ;;
  down) down ;;
  reset) down; up ;;
  readback)
    sql "select r.id, v.brand || ' ' || v.model || ' (' || v.license_plate || ')' as vehicle,
                v.requires_approval as appr, r.user_id as usr, r.state,
                to_char(r.start_time at time zone 'UTC' at time zone 'Europe/Prague', 'YYYY-MM-DD HH24:MI') as start_prague,
                to_char(r.end_time   at time zone 'UTC' at time zone 'Europe/Prague', 'YYYY-MM-DD HH24:MI') as end_prague,
                to_char(r.start_time, 'MM-DD HH24:MI') as start_utc,
                to_char(r.review_deadline at time zone 'UTC' at time zone 'Europe/Prague', 'MM-DD HH24:MI') as deadline_prague,
                to_char(r.created_at, 'MM-DD HH24:MI:SS') as created_utc
         from reservations r join vehicles v on v.id = r.vehicle_id order by r.id;" ;;
  blocking)
    [ $# -eq 4 ] || { echo "usage: $0 blocking PLATE 'YYYY-MM-DD HH:MI' 'YYYY-MM-DD HH:MI'"; exit 2; }
    sql "select r.id, r.state, r.user_id as usr,
                to_char(r.start_time at time zone 'UTC' at time zone 'Europe/Prague', 'YYYY-MM-DD HH24:MI') as start_prague,
                to_char(r.end_time   at time zone 'UTC' at time zone 'Europe/Prague', 'YYYY-MM-DD HH24:MI') as end_prague
         from reservations r join vehicles v on v.id = r.vehicle_id
         where v.license_plate = '$2' and r.state in ('CONFIRMED', 'PENDING_APPROVAL')
           and r.start_time < ('$4'::timestamp at time zone 'Europe/Prague') at time zone 'UTC'
           and r.end_time   > ('$3'::timestamp at time zone 'Europe/Prague') at time zone 'UTC';" ;;
  availability)
    [ $# -eq 5 ] || { echo "usage: $0 availability VEHICLE_ID YYYY-MM-DD FROM_HOUR TO_HOUR"; exit 2; }
    curl -s -m 30 -b "tz=Europe/Prague" -X POST "$BASE/reservations/availability" \
      --data-urlencode "vehicleId=$2" --data-urlencode "userId=1" \
      --data-urlencode "startDate=$3" --data-urlencode "startHour=$4" \
      --data-urlencode "endDate=$3" --data-urlencode "endHour=$5" \
      | tr '\n' ' ' | grep -o '<div id="availability-status"[^/]*<span[^>]*>[^<]*' | sed 's/.*>//' \
      | sed 's/^/OP-02 answer: /' || echo "OP-02 answer: (none found)" ;;
  *) sed -n '2,16p' "$0"; exit 2 ;;
esac
