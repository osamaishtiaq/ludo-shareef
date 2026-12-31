#!/usr/bin/env bash
# Builds the engine for the browser and serves the web game. Usage: scripts/web.sh [port]
set -euo pipefail
cd "$(dirname "$0")/.."
. scripts/env.sh
./gradlew -q :core:syncWebEngine
echo "Ludo Shareef: http://localhost:${1:-8080}"
exec python3 -m http.server "${1:-8080}" --bind 127.0.0.1 --directory web
