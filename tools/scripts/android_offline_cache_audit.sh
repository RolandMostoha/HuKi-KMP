#!/usr/bin/env bash
# Audits the offline tile store against Mapbox's tile cache on a connected device (debug build, run-as).
# Usage: android_offline_cache_audit.sh [device-serial] [package]
set -euo pipefail

SERIAL="${1:-$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')}"
PACKAGE="${2:-hu.mostoha.mobile.android.huki.debug}"
WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

copy() {
  adb -s "$SERIAL" exec-out run-as "$PACKAGE" sh -c "cat '$1' 2>/dev/null" > "$2" || true
}

for suffix in "" "-wal" "-shm"; do
  copy "files/.mapbox/map_data/map_data.db$suffix" "$WORK_DIR/map_data.db$suffix"
  copy "databases/huki.db$suffix" "$WORK_DIR/huki.db$suffix"
  copy "files/.mapbox/tile_store/metadata.db$suffix" "$WORK_DIR/metadata.db$suffix"
done
mkdir -p "$WORK_DIR/offline_tiles"
adb -s "$SERIAL" exec-out run-as "$PACKAGE" sh -c "cd no_backup && tar cf - offline_tiles 2>/dev/null" \
  | tar xf - -C "$WORK_DIR" 2>/dev/null || true

echo "Device: $SERIAL ($PACKAGE)"
python3 -I "$(dirname "$0")/shared_offline_cache_audit.py" \
  "$WORK_DIR/map_data.db" "$WORK_DIR/huki.db" "$WORK_DIR/offline_tiles" "$WORK_DIR/metadata.db"
