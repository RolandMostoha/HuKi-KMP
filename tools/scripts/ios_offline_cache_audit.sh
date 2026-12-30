#!/usr/bin/env bash
# Audits the offline tile store against Mapbox's tile cache on a simulator.
# Usage: ios_offline_cache_audit.sh [simulator-udid]
set -euo pipefail

UDID="${1:-booted}"
CONTAINER="$(xcrun simctl get_app_container "$UDID" hu.mostoha.mobile.ios.huki data)"
SUPPORT="$CONTAINER/Library/Application Support"
WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

for suffix in "" "-wal" "-shm"; do
  cp "$SUPPORT/.mapbox/map_data/map_data.db$suffix" "$WORK_DIR/map_data.db$suffix" 2>/dev/null || true
  cp "$CONTAINER/Documents/huki.db$suffix" "$WORK_DIR/huki.db$suffix" 2>/dev/null || true
  cp "$SUPPORT/.mapbox/tile_store/metadata.db$suffix" "$WORK_DIR/metadata.db$suffix" 2>/dev/null || true
done

echo "Simulator: $UDID"
python3 -I "$(dirname "$0")/shared_offline_cache_audit.py" \
  "$WORK_DIR/map_data.db" "$WORK_DIR/huki.db" "$SUPPORT/offline_tiles" "$WORK_DIR/metadata.db"
