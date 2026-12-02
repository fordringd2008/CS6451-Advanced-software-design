#!/bin/bash
cd "$(dirname "$0")" || exit 1
docker compose down
read -p "hotel-loyalty stopped. Press Enter to close"
