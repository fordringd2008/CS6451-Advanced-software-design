#!/bin/zsh
# Double-click in Finder: builds and tests all four services, output saved to build.log
cd "$(dirname "$0")"
./mvnw clean verify 2>&1 | tee build.log
echo
echo "Done. Output saved to build.log — you can close this window."
