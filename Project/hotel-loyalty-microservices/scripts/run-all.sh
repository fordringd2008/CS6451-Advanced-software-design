#!/usr/bin/env bash
# Starts the four services in the background (logs in ./logs). Stop them with scripts/stop-all.sh.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
./mvnw -q -DskipTests install
for svc in identity-service points-service catalog-service redemption-service; do
  # Start from the service directory so its relative ./data H2 path resolves there.
  # Redirect stdin too, so the background JVM never holds the caller's terminal or pipe.
  (cd "$svc" && exec nohup java -jar "target/$svc-0.0.1-SNAPSHOT.jar" > "../logs/$svc.log" 2>&1 < /dev/null) &
  echo $! > "logs/$svc.pid"
  echo "started $svc (log: logs/$svc.log)"
done
echo "Ports: identity 8081 · points 8082 · catalog 8083 · redemption 8084"
