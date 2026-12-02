#!/bin/bash
# Double-click in Finder. Runs, in order, writing everything to Tools/verify/logs:
#   1. monolith test suite          (hotel-loyalty: ./mvnw clean test)
#   2. microservices test suite     (hotel-loyalty-microservices: ./mvnw clean verify)
#   3. starts the monolith on :8080 and the four services on :8081-8084 (fresh seed data)
#   4. scripts/parity_check.py: the same requests to both systems, response by response
#   5. stops everything again
cd "$(dirname "$0")" || exit 1
export PATH="/usr/local/bin:/opt/homebrew/bin:/Applications/Docker.app/Contents/Resources/bin:$PATH"
HERE="$(pwd)"; ROOT="$(cd ../../Project && pwd)"; MONO="$ROOT/hotel-loyalty"; MS="$ROOT/hotel-loyalty-microservices"
LOGS="$HERE/logs"; rm -rf "$LOGS"; mkdir -p "$LOGS"
SUMMARY="$LOGS/SUMMARY.txt"; : > "$SUMMARY"
say() { echo "$*" | tee -a "$SUMMARY"; }
port_busy() { lsof -nP -iTCP:"$1" -sTCP:LISTEN >/dev/null 2>&1; }

say "== Verification run $(date)"
say "java: $(java -version 2>&1 | head -1)   python3: $(python3 --version 2>&1)"

# 0. Free the ports: Docker monolith container, earlier runs of the services
if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
  (cd "$MONO" && docker compose down >/dev/null 2>&1)
  (cd "$MS" && docker compose down >/dev/null 2>&1)   # microservice containers hold 8081-8084
fi
(cd "$MS" && ./scripts/stop-all.sh >/dev/null 2>&1)
sleep 2
for p in 8080 8081 8082 8083 8084; do
  if port_busy $p; then say "Port $p is in use:"; lsof -nP -iTCP:$p -sTCP:LISTEN | tee -a "$SUMMARY"; fi
done

# 1. Monolith tests
say ""; say "== 1. Monolith tests (log: logs/1-monolith-tests.log)"
(cd "$MONO" && ./mvnw -B clean test) > "$LOGS/1-monolith-tests.log" 2>&1
say "exit code: $?"; grep -E "Tests run:.*Fail" "$LOGS/1-monolith-tests.log" | tail -1 | tee -a "$SUMMARY"
mkdir -p "$LOGS/surefire/monolith"; cp "$MONO"/target/surefire-reports/*.xml "$LOGS/surefire/monolith/" 2>/dev/null

# 2. Microservices tests
say ""; say "== 2. Microservices tests (log: logs/2-microservices-tests.log)"
(cd "$MS" && ./mvnw -B clean verify) > "$LOGS/2-microservices-tests.log" 2>&1
say "exit code: $?"; grep -E "Tests run:.*Fail|BUILD|Reactor Summary|SUCCESS|FAILURE" "$LOGS/2-microservices-tests.log" | grep -E "Tests run|SUCCESS|FAILURE" | tail -8 | tee -a "$SUMMARY"
for s in identity points catalog redemption; do
  mkdir -p "$LOGS/surefire/$s-service"; cp "$MS/$s-service"/target/surefire-reports/*.xml "$LOGS/surefire/$s-service/" 2>/dev/null
done

# 3. Start both systems
say ""; say "== 3. Starting the monolith on :8080 and the microservices on :8081-8084"
(cd "$MONO" && nohup ./mvnw -B -q spring-boot:run > "$LOGS/monolith-run.log" 2>&1 < /dev/null &)
(cd "$MS" && ./start.sh --no-open) > "$LOGS/microservices-start.log" 2>&1
say "microservices start exit code: $?"
for i in $(seq 1 90); do
  code=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/login || true)
  [ "$code" = "200" ] && break; sleep 2
done
say "monolith http://localhost:8080/login -> HTTP $code"
for p in 8081 8082 8083 8084; do say "service :$p -> HTTP $(curl -s -o /dev/null -w '%{http_code}' http://localhost:$p/v3/api-docs)"; done

# 4. Behavioural parity, request by request
say ""; say "== 4. Parity check (log: logs/3-parity.log)"
(cd "$MS" && python3 scripts/parity_check.py) > "$LOGS/3-parity.log" 2>&1
say "exit code: $?"; tail -1 "$LOGS/3-parity.log" | tee -a "$SUMMARY"

# 5. Stop everything
(cd "$MS" && ./scripts/stop-all.sh) >/dev/null 2>&1
for pid in $(lsof -nP -t -iTCP:8080 -sTCP:LISTEN 2>/dev/null); do kill "$pid" 2>/dev/null; done
pkill -f "hotel-loyalty.*spring-boot:run" 2>/dev/null
say ""; say "== Finished $(date). All services stopped."
echo; echo "Done. Results in Tools/verify/logs (SUMMARY.txt). You can close this window."
