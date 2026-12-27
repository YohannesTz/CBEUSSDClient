#!/usr/bin/env bash
# Signs app/src/main/assets/services.json into docs/services.json. Commit and push that, and phones offer it within a few hours.
# Raise "version" in it first: phones ignore a version they already have.
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME=${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}
./gradlew -q :app:testDebugUnitTest || { echo "The menus fail the tests. Not signed."; exit 1; }
python3 tools/sign.py app/src/main/assets/services.json docs/services.json
echo "Now commit and push docs/services.json"
