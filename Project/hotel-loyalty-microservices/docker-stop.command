#!/usr/bin/env bash
# Stops and removes the four containers. Data stays in the Docker volumes.
# To reset all data as well: docker compose down -v
cd "$(dirname "$0")"
export PATH="/usr/local/bin:/opt/homebrew/bin:/Applications/Docker.app/Contents/Resources/bin:$PATH"
docker compose down
echo "Microservice containers stopped."
