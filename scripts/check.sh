#!/usr/bin/env bash
# Everything that must pass before work is called done.
set -euo pipefail
cd "$(dirname "$0")/.."
. scripts/env.sh
node art/build.mjs --check
for file in web/js/*.js; do node --check --input-type=module < "$file"; done
# One Gradle call, so independent tasks run at the same time.
./gradlew :core:jvmTest :core:jsNodeTest :core:syncWebEngine \
  :android:testDebugUnitTest :android:lintDebug :android:assembleDebug --continue --console=plain "$@"
echo "All checks passed."
