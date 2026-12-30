#!/bin/bash
# Switches real airplane mode on a physical iPhone through a small UI test runner
# (tools/ios_airplane_runner) that drives the Settings app. HuKi and its data are not touched.
#
# Usage:
#   tools/scripts/ios_airplane_mode.sh on [minutes]   go offline; back online by itself after [minutes] (default 10)
#   tools/scripts/ios_airplane_mode.sh off            go back online now
#
# The iPhone has to be online when "on" starts, connected with a USB cable, and unlocked.
# Env overrides: DEVICE_ID (UDID), DEVELOPMENT_TEAM (default: auto-detected).

set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
PROJECT="$REPO_ROOT/tools/ios_airplane_runner/AirplaneRunner.xcodeproj"
DERIVED_DATA="$REPO_ROOT/build/ios-airplane-dd"
LOG="$DERIVED_DATA/session.log"
PID_FILE="$DERIVED_DATA/session.pid"
NOTIFICATION="hu.mostoha.huki.airplane.off"

session_running() { [ -f "$PID_FILE" ] && ps -p "$(cat "$PID_FILE")" -o command= | grep xcodebuild >/dev/null; }

fail() {
    echo "Error: $1"
    grep -E "error:|not trusted|locked" "$LOG" 2>/dev/null | cut -c1-300 | head -5 || true
    exit 1
}

DEVICE_ID="${DEVICE_ID:-$(xcrun devicectl list devices 2>/dev/null | grep -i iphone | grep -w physical \
    | grep -w connected | grep -oE '[0-9A-F]{8}-[0-9A-F]{16}' | head -1 || true)}"
[ -n "$DEVICE_ID" ] || { echo "Error: no connected physical iPhone."; exit 1; }

case "${1:-}" in
    on)
        session_running && { echo "Error: an offline session is already running."; exit 1; }
        DETAILS="$(xcrun devicectl device info details --device "$DEVICE_ID" 2>/dev/null || true)"
        grep -qi "Transport Type: wired" <<< "$DETAILS" || { echo "Error: connect the iPhone with a USB cable."; exit 1; }
        TEAM="${DEVELOPMENT_TEAM:-$(security find-certificate -a -c "Apple Development" -p 2>/dev/null \
            | openssl x509 -noout -subject 2>/dev/null | grep -oE 'OU ?= ?[A-Z0-9]+' | head -1 | grep -oE '[A-Z0-9]+$' || true)}"
        mkdir -p "$DERIVED_DATA"
        TEST_RUNNER_OFFLINE_MINUTES="${2:-10}" nohup xcodebuild test -project "$PROJECT" -scheme Airplane \
            -destination "id=$DEVICE_ID" -destination-timeout 30 -derivedDataPath "$DERIVED_DATA" \
            -allowProvisioningUpdates DEVELOPMENT_TEAM="$TEAM" > "$LOG" 2>&1 < /dev/null &
        echo $! > "$PID_FILE"
        for _ in $(seq 1 90); do
            grep -q "AIRPLANE_ON" "$LOG" && { echo "Airplane mode is on."; exit 0; }
            session_running || fail "the runner stopped before going offline."
            sleep 1
        done
        fail "timed out, see $LOG"
        ;;
    off)
        session_running || { echo "Error: no offline session is running."; exit 1; }
        xcrun devicectl device notification post --device "$DEVICE_ID" --name "$NOTIFICATION" >/dev/null
        for _ in $(seq 1 45); do
            grep -q "AIRPLANE_OFF" "$LOG" && { echo "Airplane mode is off."; exit 0; }
            session_running || fail "the runner stopped, check the iPhone."
            sleep 1
        done
        fail "timed out, check the iPhone and $LOG"
        ;;
    *) sed -n '5,7p' "$0"; exit 2 ;;
esac
