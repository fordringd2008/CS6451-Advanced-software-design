#!/bin/bash
# Starts Service Cutter (Gysel et al., 2016) in Docker and opens it at http://localhost:8090
cd "$(dirname "$0")/ServiceCutter" || exit 1
LOG="../service-cutter-start.log"; exec > >(tee "$LOG") 2>&1
echo "== $(date)  Starting Service Cutter"
if ! docker info >/dev/null 2>&1; then
  echo "Docker is not running - starting Docker Desktop..."
  open -a Docker
  for i in $(seq 1 60); do docker info >/dev/null 2>&1 && break; sleep 3; done
fi
docker info >/dev/null 2>&1 || { echo "ERROR: Docker did not start. Open Docker Desktop and run this again."; read -p "Press Enter to close"; exit 1; }
docker compose version && docker version --format 'Docker {{.Server.Version}} ({{.Server.Arch}})'
echo "== Pulling images (first run can take several minutes)"
docker compose -f docker-compose.yml -f docker-compose.mac.yml pull || { echo "ERROR: image pull failed"; read -p "Press Enter to close"; exit 1; }
docker compose -f docker-compose.yml -f docker-compose.mac.yml up -d || { echo "ERROR: docker compose up failed"; read -p "Press Enter to close"; exit 1; }
echo "== Waiting for the editor on http://localhost:8090 (up to 5 minutes under emulation)"
for i in $(seq 1 100); do
  code=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8090/ || true)
  [ "$code" = "200" ] && break; sleep 3
done
docker compose -f docker-compose.yml -f docker-compose.mac.yml ps
echo "HTTP status of http://localhost:8090 : $code"
if [ "$code" = "200" ]; then echo "== Service Cutter is running."; open http://localhost:8090
else echo "== Not ready yet. Recent logs:"; docker compose -f docker-compose.yml -f docker-compose.mac.yml logs --tail=40; fi
read -p "Press Enter to close this window (Service Cutter keeps running)"
