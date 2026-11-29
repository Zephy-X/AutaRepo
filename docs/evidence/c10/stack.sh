#!/usr/bin/env bash
# Disposable C10 stack: own network, own PostgreSQL container, app container running the tested jar.
# Usage: copy target/autorepo-0.0.1-SNAPSHOT.jar to app.jar next to this script, then stack.sh up | down
set -euo pipefail
export MSYS_NO_PATHCONV=1
DIR="$(cd "$(dirname "$0")" && pwd -W 2>/dev/null || pwd)"
NET=c10net DB=c10_postgres APP=c10_app

case "${1:-}" in
  up)
    docker network create "$NET" >/dev/null
    PW="$(head -c 18 /dev/urandom | base64 | tr -dc 'A-Za-z0-9')"
    docker run -d --name "$DB" --network "$NET" \
      -e POSTGRES_DB=autorepo_c10 -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD="$PW" postgres:16 >/dev/null
    until docker exec "$DB" pg_isready -U postgres -d autorepo_c10 >/dev/null 2>&1; do sleep 1; done
    docker run -d --name "$APP" --network "$NET" -p 18090:8080 -v "$DIR/app.jar:/c10/app.jar:ro" \
      -e SPRING_PROFILES_ACTIVE=local \
      -e SPRING_DATASOURCE_URL=jdbc:postgresql://$DB:5432/autorepo_c10 \
      -e SPRING_DATASOURCE_USERNAME=postgres -e SPRING_DATASOURCE_PASSWORD="$PW" \
      -e SPRING_JPA_PROPERTIES_HIBERNATE_SHOW_SQL=false \
      --entrypoint java autarepo-app:latest -jar /c10/app.jar >/dev/null
    for _ in $(seq 1 90); do
      curl -s -m 5 -o /dev/null http://127.0.0.1:18090/reservations && { echo "stack up"; exit 0; }
      sleep 1
    done
    echo "app did not start"; exit 1 ;;
  down)
    docker rm -f "$APP" "$DB" >/dev/null 2>&1 || true
    docker network rm "$NET" >/dev/null 2>&1 || true
    echo "stack removed" ;;
  *) echo "usage: $0 up|down"; exit 2 ;;
esac
