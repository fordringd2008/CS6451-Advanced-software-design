#!/usr/bin/env bash
# Stops the services started by run-all.sh.
cd "$(dirname "$0")/.."
for f in logs/*.pid; do
  [ -f "$f" ] || continue
  kill "$(cat "$f")" 2>/dev/null && echo "stopped $(basename "$f" .pid)"
  rm -f "$f"
done
