#!/bin/zsh
# Double-click in Finder: starts all four services and opens the login page.
cd "$(dirname "$0")"
./start.sh
echo
echo "Services keep running in the background. Run ./scripts/stop-all.sh (or double-click stop.command) to stop them."
