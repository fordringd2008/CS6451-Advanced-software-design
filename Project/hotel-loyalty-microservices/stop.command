#!/bin/zsh
# Double-click in Finder: stops the four services.
cd "$(dirname "$0")"
./scripts/stop-all.sh
