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

# Locate a JDK: JAVA_HOME wins, then a sibling checkout (the usual layout for this port), then PATH.
if [ -z "${JAVA_HOME:-}" ]; then
    for candidate in "$PWD/../jdk25" "$PWD/../jdk-25" "$HOME/.jdks"/*; do
        if [ -x "$candidate/bin/java" ]; then
            export JAVA_HOME="$candidate"
            break
        fi
    done
fi
if [ -n "${JAVA_HOME:-}" ]; then
    export PATH="$JAVA_HOME/bin:$PATH"
fi

# The dev server refuses to start until the EULA is accepted.
mkdir -p run
printf 'eula=true\n' > run/eula.txt

# Keep the Gradle caches inside the workspace by default so nothing is written to the home directory.
if [ -z "${GRADLE_USER_HOME:-}" ] && [ -d "$PWD/../gradle-home" ]; then
    export GRADLE_USER_HOME="$PWD/../gradle-home"
fi

# The world has to exist before a data pack can be installed into it. Start the server in the
# background, wait until it wrote level.dat and stop it again instead of burning the whole timeout.
if [ ! -f run/world/level.dat ]; then
    echo "creating the test world (first start)"
    BOOT_LOG="${LOG%.log}-bootstrap.log"
    ./gradlew runServer --console=plain >"$BOOT_LOG" 2>&1 &
    boot_pid=$!
    for _ in $(seq 1 300); do
        if [ -f run/world/level.dat ]; then
            break
        fi
        if ! kill -0 "$boot_pid" 2>/dev/null; then
            break
        fi
        sleep 1
    done
    sleep 5
    kill "$boot_pid" 2>/dev/null || true
    pkill -f "devlaunchinjector" 2>/dev/null || true
    wait "$boot_pid" 2>/dev/null || true
    if [ ! -f run/world/level.dat ]; then
        echo "integration test FAILED: could not create the test world, see $BOOT_LOG"
        tail -20 "$BOOT_LOG" || true
        exit 1
    fi
fi

rm -rf run/world/datapacks/cfmtest
mkdir -p run/world/datapacks
cp -r tools/itest/cfmtest run/world/datapacks/cfmtest

echo "running the integration test, server log: $LOG"
./gradlew runServer --console=plain >"$LOG" 2>&1 &
server_pid=$!
for _ in $(seq 1 "$TIMEOUT"); do
    if grep -q "CFMTEST_DONE" "$LOG" 2>/dev/null; then
        break
    fi
    if ! kill -0 "$server_pid" 2>/dev/null; then
        break
    fi
    sleep 1
done
sleep 2
kill "$server_pid" 2>/dev/null || true
pkill -f "devlaunchinjector" 2>/dev/null || true
wait "$server_pid" 2>/dev/null || true

if grep -q "CFMTEST_FAIL" "$LOG"; then
    echo "integration test FAILED"
    grep "CFMTEST" "$LOG"
    exit 1
fi

missing=0
for token in CFMTEST_LOAD_RAN CFMTEST_PLACED CFMTEST_IS_TOASTER CFMTEST_PASS_TOAST CFMTEST_PASS_TOAST_TYPE CFMTEST_PASS_OVEN CFMTEST_PASS_MICROWAVE CFMTEST_PASS_GRILL CFMTEST_PASS_PERSIST CFMTEST_ALARM_SETUP CFMTEST_PASS_ALARM CFMTEST_PASS_ALARM_POWER; do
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
