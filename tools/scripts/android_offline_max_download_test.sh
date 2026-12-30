#!/bin/bash
# Downloads the largest allowed offline area of every layer, one layer at a time from an empty store, and prints a
# Markdown table with the result, time and size. Debug builds only.
# Every tile server gets up to ~10,000 requests per run: use it as a smoke test before a release, not in a loop.
# Usage: android_offline_max_download_test.sh [device-serial] [layer-id ...]

set -euo pipefail

serial="${1:-$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')}"
[ $# -gt 0 ] && shift
layers=("$@")
if [ ${#layers[@]} -eq 0 ]; then
  layers=(mapbox:OUTDOORS mapbox:CITY mapbox:SATELLITE tileset:turistautak
    raster:freemap-hiking raster:waymarked-cycling raster:tuhu raster:opentopo)
fi
package="hu.mostoha.mobile.android.huki.debug"
timeout_seconds=3600
out="$(cd "$(dirname "$0")/../.." && pwd)/build/regression/offline_max_download/$(date +%Y%m%d_%H%M%S)"
mkdir -p "$out"

device() { adb -s "$serial" "$@" </dev/null; }

# The probe deletes every offline area: only its own may be lost
for suffix in "" -wal -shm; do
  device exec-out "run-as $package cat databases/huki.db$suffix 2>/dev/null" > "$out/huki.db$suffix" || true
done
areas=$(sqlite3 "$out/huki.db" "SELECT count(*) FROM offline_area WHERE name != 'Tile probe'")
rm -f "$out"/huki.db*
if [ "$areas" != "0" ]; then
  echo "The device has $areas offline areas, which this test would delete. Delete them in the app first." >&2
  exit 1
fi

# A sleeping Mac freezes the emulator in the middle of a download
caffeinate -i -w $$ &

stay_on=$(device shell settings get global stay_on_while_plugged_in | tr -d '\r')
restore() {
  [ -n "${log_pid:-}" ] && kill "$log_pid" 2>/dev/null
  device shell settings put global stay_on_while_plugged_in "$stay_on"
}
trap restore EXIT
device shell svc power stayon true

table="$out/results.md"
{
  echo "| Layer | Result | Stored | Failed | Downloaded | On disk | Time | Answers |"
  echo "|-------|--------|--------|--------|------------|---------|------|---------|"
} > "$table"

for layer in "${layers[@]}"; do
  log="$out/${layer//:/_}.log"
  echo "$(date +%T) $layer"
  device shell am force-stop "$package"
  device logcat -c
  adb -s "$serial" logcat -v time </dev/null > "$log" 2>/dev/null &
  log_pid=$!
  device shell am start -n "$package/hu.mostoha.mobile.kmp.huki.MainActivity" --ez skipWhatsNew true \
    --ez offlineTileProbe true --es offlineTileProbeLayer "$layer" >/dev/null
  end=$((SECONDS + timeout_seconds))
  until grep -qE "TileProbe: (Done|Unknown)|FATAL EXCEPTION" "$log" || [ $SECONDS -ge $end ]; do sleep 2; done
  kill "$log_pid" 2>/dev/null || true
  wait "$log_pid" 2>/dev/null || true
  log_pid=""
  result=$(grep -o "RESULT|.*" "$log" | tr -d '\r' || true)
  if [ -z "$result" ]; then
    echo "| $layer | NO RESULT, see $log | | | | | | |" >> "$table"
    continue
  fi
  disk=$(device shell "run-as $package du -sck no_backup/offline_tiles files/.mapbox/tile_store" | awk 'END {print $1}')
  echo "$result" | awk -F'|' -v disk="$disk" '{
    printf "| %s | %s | %s / %s | %s | %.0f MB | %.0f MB | %d:%02d | %s |\n",
      $2, $3, $4, $5, $6, $7 / 1000000, disk / 1000, $8 / 60, $8 % 60, $9 }' >> "$table"
  tail -1 "$table"
done

echo
cat "$table"
echo
echo "Logs: $out"
echo "The last layer's area \"Tile probe\" is still on the device, delete it in Offline areas."
if tail -n +3 "$table" | grep -qvE "^\| [^|]+ \| OK \|"; then exit 1; fi
