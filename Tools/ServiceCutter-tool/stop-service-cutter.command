#!/bin/bash
cd "$(dirname "$0")/ServiceCutter" || exit 1
docker compose -f docker-compose.yml -f docker-compose.mac.yml down
read -p "Service Cutter stopped. Press Enter to close"
