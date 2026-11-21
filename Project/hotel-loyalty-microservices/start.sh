#!/usr/bin/env bash
# One command to run everything: stops old instances, builds, starts the four services,
# waits until all of them answer, then opens the login page in the default browser.
#   ./start.sh            build + start + open browser
#   ./start.sh --no-open  same, without opening the browser
# Stop everything with ./scripts/stop-all.sh
set -euo pipefail
cd "$(dirname "$0")"

PORTS=(8081 8082 8083 8084)
NAMES=(identity points catalog redemption)
URL="http://localhost:8081/"

./scripts/stop-all.sh >/dev/null 2>&1 || true
# A stopped JVM needs a moment to release its port.
for _ in $(seq 1 20); do
  busy=0
  for p in "${PORTS[@]}"; do lsof -iTCP:"$p" -sTCP:LISTEN >/dev/null 2>&1 && busy=1; done
  [ "$busy" -eq 0 ] && break
  sleep 0.5
done
for p in "${PORTS[@]}"; do
  if lsof -iTCP:"$p" -sTCP:LISTEN >/dev/null 2>&1; then
    echo "Port $p is already in use by another process. Free it and try again:" >&2
    lsof -iTCP:"$p" -sTCP:LISTEN >&2
    exit 1
  fi
done

echo "Building and starting the four services (first build downloads dependencies)..."
./scripts/run-all.sh

printf 'Waiting for services'
for _ in $(seq 1 90); do
  ready=0
  for p in "${PORTS[@]}"; do
    curl -s -o /dev/null "http://localhost:$p/v3/api-docs" && ready=$((ready + 1))
  done
  [ "$ready" -eq "${#PORTS[@]}" ] && break
  printf '.'; sleep 1
done
echo

if [ "$ready" -ne "${#PORTS[@]}" ]; then
  for i in "${!PORTS[@]}"; do
    curl -s -o /dev/null "http://localhost:${PORTS[$i]}/v3/api-docs" \
      || echo "  ${NAMES[$i]}-service (:${PORTS[$i]}) did not start — see logs/${NAMES[$i]}-service.log" >&2
  done
  exit 1
fi

echo "All services are up."
echo "  Guest login: $URL   (guest / guest123)
  Admin login: ${URL}?portal=admin   (admin / admin123)"
echo "  Stop       : ./scripts/stop-all.sh"
if [ "${1:-}" != "--no-open" ]; then
  if command -v open >/dev/null; then open "$URL"; elif command -v xdg-open >/dev/null; then xdg-open "$URL"; fi
fi
