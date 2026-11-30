#!/usr/bin/env bash
# Helpers for the C10 trials. Every POST prints status, redirect target, duration and the flash message shown afterwards.
BASE=http://localhost:18090
JAR="${C10_WORK:-${TMPDIR:-/tmp}}/c10-cookies.txt"
[ -f "$JAR" ] || printf 'localhost\tFALSE\t/\tFALSE\t0\ttz\tEurope/Prague\n' > "$JAR"

flash() {
  python -I -c '
import re, sys
html = sys.stdin.read()
found = re.findall(r"alert alert-(success|error) shadow-lg\">\s*<span>([^<]*)", html)
print("\n".join("flash %s: %s" % f for f in found) or "flash: (none)")'
}

post() {
  local path="$1"; shift
  local args=() f out code location
  for f in "$@"; do args+=(--data-urlencode "$f"); done
  out=$(curl -s -m 60 -b "$JAR" -c "$JAR" -o /dev/null -w "%{http_code} %{redirect_url} %{time_total}" "${args[@]}" -X POST "$BASE$path")
  echo "POST $path -> $out" | sed -E 's/ ([0-9.]+)$/ (\1 s)/'
  code=$(echo "$out" | awk '{print $1}')
  location=$(echo "$out" | awk 'NF==3 {print $2}')
  if [ -n "$location" ]; then
    curl -s -m 60 -b "$JAR" -c "$JAR" "$location" | flash
  else
    echo "(status $code, no redirect)"
  fi
}

create() { post /reservations vehicleId="$1" userId=1 startDate="$2" startHour="$3" endDate="$2" endHour="$4"; }
sql() { docker exec c10_postgres psql -U postgres -d autorepo_c10 -At -F ' | ' -c "$1"; }
