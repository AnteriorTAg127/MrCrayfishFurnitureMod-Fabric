#!/usr/bin/env bash
# Runs the in-game integration test for the furniture mod.
#
# The test is a data pack: on load it places a toaster and a cabinet with items, then ticks the
# world for fifteen seconds and verifies that
#   * the toaster block survives a save cycle,
#   * the block entity toasts the inserted bread slice and pops out a toast item,
#   * the storage block entity keeps its inventory data.
#
# Requirements: a working JDK 25 and the Gradle wrapper (see README).
set -euo pipefail

cd "$(dirname "$0")/../.."
TIMEOUT="${ITEST_TIMEOUT:-240}"
LOG="${ITEST_LOG:-build/itest-server.log}"
mkdir -p "$(dirname "$LOG")"

if [ -n "${JAVA_HOME:-}" ]; then
    export PATH="$JAVA_HOME/bin:$PATH"
fi

# The dev server refuses to start until the EULA is accepted.
mkdir -p run
printf 'eula=true\n' > run/eula.txt

# The world has to exist before a data pack can be installed into it.
if [ ! -d run/world ]; then
    echo "creating the test world (first start)"
    timeout "$TIMEOUT" ./gradlew runServer --console=plain >/dev/null 2>&1 || true
fi

rm -rf run/world/datapacks/cfmtest
mkdir -p run/world/datapacks
cp -r tools/itest/cfmtest run/world/datapacks/cfmtest

echo "running the integration test, server log: $LOG"
timeout "$TIMEOUT" ./gradlew runServer --console=plain >"$LOG" 2>&1 || true

if grep -q "CFMTEST_FAIL" "$LOG"; then
    echo "integration test FAILED"
    grep "CFMTEST" "$LOG"
    exit 1
fi

missing=0
for token in CFMTEST_LOAD_RAN CFMTEST_PLACED CFMTEST_IS_TOASTER CFMTEST_PASS_TOAST CFMTEST_PASS_TOAST_TYPE CFMTEST_PASS_PERSIST; do
    if ! grep -q "$token" "$LOG"; then
        echo "integration test FAILED: missing $token"
        missing=1
    fi
done
if [ "$missing" -ne 0 ]; then
    grep "CFMTEST" "$LOG" || true
    exit 1
fi

echo "integration test PASSED"
grep "CFMTEST" "$LOG"
