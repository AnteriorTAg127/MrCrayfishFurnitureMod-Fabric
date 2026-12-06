#!/usr/bin/env bash
# Runs the in-game integration test for the furniture mod.
#
# The test is a data pack. On world load it places a toaster, an oven, a grill, a microwave, a
# light switch with a fire alarm and a cabinet with items, then ticks the world and verifies that
#   * the toaster toasts the inserted bread slice and pops out a toast item,
#   * the cookers smelt their input into the expected output,
#   * the fire alarm rings and powers a redstone lamp,
#   * block entities keep their inventory data across the save cycle.
#
# The world is created on the first run because a data pack can only be installed into an existing
# world. Set ITEST_FRESH=1 to throw the world away and start over.
#
# Requirements: a working JDK 25 and the Gradle wrapper (see README).
set -euo pipefail

cd "$(dirname "$0")/../.."
TIMEOUT="${ITEST_TIMEOUT:-300}"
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

# Keep the Gradle caches inside the workspace by default so nothing is written to the home directory.
if [ -z "${GRADLE_USER_HOME:-}" ] && [ -d "$PWD/../gradle-home" ]; then
    export GRADLE_USER_HOME="$PWD/../gradle-home"
fi

# The dev server refuses to start until the EULA is accepted.
mkdir -p run
printf 'eula=true\n' > run/eula.txt

if [ "${ITEST_FRESH:-0}" = "1" ]; then
    rm -rf run/world
fi

# The dev server forks a real server JVM, so killing the Gradle client is not enough: wait until
# the server process really is gone, otherwise the next start hits the world session lock.
stop_servers() {
    local pid="${1:-}"
    if [ -n "$pid" ]; then
        kill "$pid" 2>/dev/null || true
    fi
    for _ in $(seq 1 60); do
        if ! pgrep -f "devlaunchinjector" >/dev/null 2>&1; then
            break
        fi
        sleep 1
    done
    pkill -f "devlaunchinjector" 2>/dev/null || true
    for _ in $(seq 1 20); do
        if ! pgrep -f "devlaunchinjector" >/dev/null 2>&1; then
            break
        fi
        sleep 1
    done
    pkill -9 -f "devlaunchinjector" 2>/dev/null || true
    if [ -n "$pid" ]; then
        wait "$pid" 2>/dev/null || true
    fi
}

# A leftover server from an interrupted run would hold the session lock and the server port.
if pgrep -f "devlaunchinjector" >/dev/null 2>&1; then
    echo "stopping a leftover dev server"
    stop_servers
fi

# The world has to exist before a data pack can be installed into it. Start the server once, wait
# until it is fully up and stop it again instead of burning the whole timeout.
if [ ! -f run/world/level.dat ]; then
    echo "creating the test world (first start)"
    BOOT_LOG="${LOG%.log}-bootstrap.log"
    ./gradlew runServer --console=plain >"$BOOT_LOG" 2>&1 &
    boot_pid=$!
    for _ in $(seq 1 300); do
        if grep -q "Done (" "$BOOT_LOG" 2>/dev/null; then
            break
        fi
        if ! kill -0 "$boot_pid" 2>/dev/null; then
            break
        fi
        sleep 1
    done
    sleep 2
    stop_servers "$boot_pid"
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
    if grep -q "already locked" "$LOG" 2>/dev/null; then
        break
    fi
    if ! kill -0 "$server_pid" 2>/dev/null; then
        break
    fi
    sleep 1
done
sleep 2
stop_servers "$server_pid"

if grep -q "already locked" "$LOG"; then
    echo "integration test FAILED: the world was still locked, rerun the script"
    exit 1
fi

if grep -q "CFMTEST_FAIL" "$LOG"; then
    echo "integration test FAILED"
    grep "CFMTEST" "$LOG"
    exit 1
fi

missing=0
for token in CFMTEST_LOAD_RAN CFMTEST_PLACED CFMTEST_IS_TOASTER CFMTEST_PASS_TOAST CFMTEST_PASS_TOAST_TYPE CFMTEST_PASS_OVEN CFMTEST_PASS_MICROWAVE CFMTEST_PASS_GRILL CFMTEST_PASS_PERSIST CFMTEST_ALARM_SETUP CFMTEST_PASS_ALARM CFMTEST_PASS_ALARM_POWER CFMTEST_PASS_LIGHT_SWITCH CFMTEST_PASS_BLENDER CFMTEST_PASS_WASH; do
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