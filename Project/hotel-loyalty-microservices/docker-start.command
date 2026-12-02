#!/usr/bin/env bash
# Double-click (or ./docker-start.command): builds the images and starts the four
# microservices in Docker, waits until all answer, then opens the login page.
cd "$(dirname "$0")"
export PATH="/usr/local/bin:/opt/homebrew/bin:/Applications/Docker.app/Contents/Resources/bin:$PATH"
LOG=logs/docker-start.log; mkdir -p logs; : > "$LOG"
exec > >(tee -a "$LOG") 2>&1

if ! docker info >/dev/null 2>&1; then
  echo "Starting Docker Desktop..."; open -a Docker
  for _ in $(seq 1 60); do docker info >/dev/null 2>&1 && break; sleep 2; done
fi
docker info >/dev/null 2>&1 || { echo "Docker is not running. Start Docker Desktop and try again."; exit 1; }

# Free the ports if the services are running locally (outside Docker)
./scripts/stop-all.sh >/dev/null 2>&1 || true

echo "Building images and starting containers (the first build downloads dependencies, a few minutes)..."
docker compose up -d --build || { echo "docker compose failed"; exit 1; }

printf 'Waiting for services'
for _ in $(seq 1 120); do
  ready=0
  for p in 8081 8082 8083 8084; do curl -s -o /dev/null "http://localhost:$p/v3/api-docs" && ready=$((ready+1)); done
  [ "$ready" -eq 4 ] && break
  printf '.'; sleep 1
done
echo
docker compose ps
if [ "$ready" -ne 4 ]; then echo "Not all services answered. Check: docker compose logs"; exit 1; fi
echo "All four services are up in Docker."
echo "  Guest login: http://localhost:8081/              (guest / guest123)"
echo "  Admin login: http://localhost:8081/?portal=admin (admin / admin123)"
echo "  Stop       : double-click docker-stop.command"
[ "${1:-}" = "--no-open" ] || open "http://localhost:8081/"
