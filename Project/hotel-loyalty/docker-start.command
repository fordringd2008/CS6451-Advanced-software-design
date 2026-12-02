#!/bin/bash
# Builds (if needed) and starts the hotel-loyalty monolith in Docker, then opens http://localhost:8080
cd "$(dirname "$0")" || exit 1
exec > >(tee docker-start.log) 2>&1
echo "== $(date)  Starting hotel-loyalty (monolith) in Docker"
if ! docker info >/dev/null 2>&1; then
  echo "Docker is not running - starting Docker Desktop..."; open -a Docker
  for i in $(seq 1 60); do docker info >/dev/null 2>&1 && break; sleep 3; done
fi
docker info >/dev/null 2>&1 || { echo "ERROR: Docker is not running."; read -p "Press Enter to close"; exit 1; }
if lsof -nP -iTCP:8080 -sTCP:LISTEN 2>/dev/null | grep -v -i docker | grep -q LISTEN; then
  echo "ERROR: port 8080 is already used by another program (probably ./mvnw spring-boot:run). Stop it first:"
  lsof -nP -iTCP:8080 -sTCP:LISTEN; read -p "Press Enter to close"; exit 1
fi
echo "== Building image (first time: several minutes to download Maven dependencies)"
docker compose up -d --build || { echo "ERROR: docker compose failed"; read -p "Press Enter to close"; exit 1; }
echo "== Waiting for http://localhost:8080 ..."
for i in $(seq 1 60); do
  code=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/login || true)
  [ "$code" = "200" ] && break; sleep 3
done
docker compose ps
if [ "$code" = "200" ]; then
  echo "== hotel-loyalty is running: http://localhost:8080  (guest/guest123, admin/admin123)"
  open http://localhost:8080
else
  echo "== Not ready (HTTP $code). Recent logs:"; docker compose logs --tail=60
fi
read -p "Press Enter to close this window (the app keeps running in Docker)"
