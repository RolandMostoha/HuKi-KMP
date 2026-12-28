#!/usr/bin/env python3
"""
Audits HuKi's offline tile state against Mapbox's tile cache, from copies of the app's files.

Usage: shared_offline_cache_audit.py <map_data.db> <huki.db> <offline_tiles dir> <tile_store metadata.db>
Prefer the platform wrappers: android_offline_cache_audit.sh / ios_offline_cache_audit.sh.

Exit code 1 when an ERROR is found: a tile the map would leave blank, or a Mapbox tile store the storage card can't
read (rerun after every Mapbox update).
"""

from __future__ import annotations

import base64
import os
import re
import sqlite3
import sys
import time
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
EMPTY_TILE_KOTLIN = REPO_ROOT / "shared/src/commonMain/kotlin/hu/mostoha/mobile/kmp/huki/util/EmptyTileResponse.kt"
USAGE_READER_KOTLIN = (
    REPO_ROOT / "shared/src/commonMain/kotlin/hu/mostoha/mobile/kmp/huki/repository/DefaultMapboxTileStoreUsageReader.kt"
)
HIKING_STYLE_KOTLIN = REPO_ROOT / "shared/src/commonMain/kotlin/hu/mostoha/mobile/kmp/huki/util/HikingOfflineStyle.kt"
HIKING_VECTOR_KOTLIN = REPO_ROOT / "shared/src/commonMain/kotlin/hu/mostoha/mobile/kmp/huki/theme/HikingVectorStyle.kt"
OFFLINE_RASTER_MAX_ZOOM = 17
SAMPLE_COUNT = 5
# Tile URL fragment → offline layer key, as OfflineTileUrlMatcher matches them (downloadableRasterLayers)
LAYER_KEYS = [
    ("freemap.sk/o/hiking/", "freemap-hiking"),
    ("waymarkedtrails.org/cycling/", "waymarked-cycling"),
    ("map.turistautak.hu/tiles/turistautak/", "tuhu"),
    ("tile.opentopomap.org/", "opentopo"),
]


def empty_tile_constants() -> tuple[bytes, str]:
    source = EMPTY_TILE_KOTLIN.read_text()
    base64_block = source.split("Base64.decode(", 1)[1].split(")", 1)[0]
    png = base64.b64decode("".join(re.findall(r'"([A-Za-z0-9+/=]+)"', base64_block)))
    etag = re.search(r'const val ETAG = "(.*)"', source).group(1).replace('\\"', '"')
    return png, etag


def layer_key(url_template: str) -> str | None:
    return next((key for fragment, key in LAYER_KEYS if fragment in url_template), None)


def stored_ancestor(z: int, x: int, y: int) -> tuple[int, int, int]:
    depth = z - OFFLINE_RASTER_MAX_ZOOM
    return (z, x, y) if depth <= 0 else (OFFLINE_RASTER_MAX_ZOOM, x >> depth, y >> depth)


def main() -> int:
    if len(sys.argv) != 5:
        print(__doc__)
        return 2
    map_data_db, huki_db, tiles_dir, tile_store_db = sys.argv[1], sys.argv[2], Path(sys.argv[3]), sys.argv[4]
    placeholder_png, placeholder_etag = empty_tile_constants()
    now = int(time.time())
    errors = 0

    huki = sqlite3.connect(huki_db)
    areas = huki.execute("select id, name, status, layerIds from offline_area order by createdAt").fetchall()
    stored = {
        (layer, z, x, y): bool(is_empty)
        for layer, z, x, y, is_empty in huki.execute("select layerKey, z, x, y, isEmpty from offline_tile")
    }
    area_tiles = huki.execute("select areaId, layerKey, z, x, y from offline_area_tile").fetchall()
    area_ids = {area[0] for area in areas}

    print("== HuKi offline store")
    print(f"areas: {len(areas)}")
    for area_id, name, status, layer_ids in areas:
        print(f"  - {name} [{status}] layers={layer_ids}")
    file_rows = sum(1 for is_empty in stored.values() if not is_empty)
    print(f"stored tiles: {len(stored)} ({file_rows} with a file, {len(stored) - file_rows} empty rows)")

    print("\n== Store consistency")
    missing_files = [key for key, is_empty in stored.items() if not is_empty and not (tiles_dir / "/".join(map(str, key))).is_file()]
    report("ERROR", "stored tile without its file: network answered empty, file source finds nothing → blank", missing_files)
    errors += len(missing_files)
    files_on_disk = set()
    if tiles_dir.is_dir():
        for root, _, files in os.walk(tiles_dir):
            for name in files:
                parts = Path(root, name).relative_to(tiles_dir).parts
                if len(parts) == 4 and all(part.isdigit() for part in parts[1:]):
                    files_on_disk.add((parts[0], *map(int, parts[1:])))
    report("WARN", "tile file without a stored row (wasted space)", sorted(files_on_disk - set(stored)))
    referenced = {(layer, z, x, y) for _, layer, z, x, y in area_tiles}
    report("WARN", "stored tile no area uses (not freed on delete)", sorted(set(stored) - referenced))
    report("WARN", "area tile of a deleted area", sorted({row[0] for row in area_tiles if row[0] not in area_ids}))

    print("\n== Mapbox tile cache (raster tiles HuKi intercepts)")
    cache = sqlite3.connect(map_data_db)
    rows = cache.execute(
        "select url_template, z, x, y, etag, expires, data, compressed, modified from tiles "
        "where url_template not like 'mapbox://%'",
    ).fetchall()
    placeholders = [row for row in rows if not row[7] and row[6] == placeholder_png]
    print(f"cached raster tiles: {len(rows)}, placeholders: {len(placeholders)}")

    blank = []
    blank_after_delete = []
    live_orphans = []
    expired_orphans = []
    unknown_layer = []
    for row in placeholders:
        layer = layer_key(row[0])
        if layer is None:
            unknown_layer.append(describe(row, now))
            continue
        # Without our ETag, a kept server ETag or date turns the revalidation into a 304 that keeps the placeholder
        has_server_validators = row[4] != placeholder_etag and (row[4] is not None or row[8] is not None)
        is_stored = (layer, *stored_ancestor(row[1], row[2], row[3])) in stored
        if has_server_validators:
            (blank_after_delete if is_stored else blank).append(describe(row, now))
        elif not is_stored:
            (live_orphans if (row[5] or 0) > now else expired_orphans).append(describe(row, now))
    report("ERROR", "placeholder of a tile no longer stored, with server validators: blank for its cache lifetime", blank)
    errors += len(blank)
    report("WARN", "placeholder of a stored tile, with server validators: blank once its area is deleted", blank_after_delete)
    report("WARN", "live placeholder of a tile no longer stored: blank until it expires (≤ 30 s)", live_orphans)
    report("INFO", "expired placeholder of a tile no longer stored: refetched when viewed", expired_orphans)
    report("WARN", "placeholder of a layer the audit doesn't know: add it to LAYER_KEYS", unknown_layer)

    errors += audit_tile_store(tile_store_db, areas)

    print(f"\nResult: {'FAIL' if errors else 'OK'} ({errors} error(s))")
    return 1 if errors else 0


def mapbox_regions(area_id: str, layer_ids: str) -> set:
    """
    The styles share the area's region, every vector overlay has its own (OfflineLayer.MapboxTileset.regionId).
    """
    layers = layer_ids.split(",")
    regions = {f"{area_id}:{layer.removeprefix('tileset:')}" for layer in layers if layer.startswith("tileset:")}
    return regions | ({area_id} if any(layer.startswith("mapbox:") for layer in layers) else set())


def kotlin_constant(path: Path, name: str) -> str:
    return re.search(rf'const val {name} = "(.*)"', path.read_text()).group(1)


def missing_hiking_resources(store: sqlite3.Connection, areas: list) -> list:
    """
    Offline, the hiking tiles draw only if the style pack holds the tileset's TileJSON: the map cache can be cleared.
    """
    if not any("tileset:turistautak" in (area[3] or "").split(",") for area in areas):
        return []
    style_url = kotlin_constant(HIKING_STYLE_KOTLIN, "URL")
    stored = {
        url
        for (url,) in store.execute(
            "select r.url from resources r join group_resources gr on gr.resource_id = r.id "
            "join groups g on g.id = gr.group_id where g.name = ? and r.bytes > 0",
            (style_url,),
        )
    }
    return sorted({style_url, kotlin_constant(HIKING_VECTOR_KOTLIN, "TILESET_URL")} - stored)


def audit_tile_store(tile_store_db: str, areas: list) -> int:
    """
    Runs the storage card's own query on Mapbox's tile store, whose schema is Mapbox's internal one.
    """
    print("\n== Mapbox tile store (storage card)")
    mapbox_region_ids = {region_id for area in areas for region_id in mapbox_regions(area[0], area[3] or "")}
    if not os.path.exists(tile_store_db):
        if mapbox_region_ids:
            report("ERROR", "tile store database missing while Mapbox areas exist", [tile_store_db])
            return 1
        print("  ok    no tile store yet")
        return 0
    query = re.search(r'USAGE_QUERY = """(.*?)"""', USAGE_READER_KOTLIN.read_text(), re.S).group(1)
    store = sqlite3.connect(f"file:{tile_store_db}?mode=ro", uri=True)
    try:
        packs, tile_bytes, resource_bytes = store.execute(query).fetchone()
        regions = store.execute("select name, required_count, completed_bytes from groups").fetchall()
    except sqlite3.Error as error:
        report("ERROR", "storage card query fails: the Mapbox schema changed", [str(error)])
        return 1
    region_names = {name for name, _, _ in regions}
    print(f"unique tile packs: {packs}, size: {(tile_bytes + resource_bytes) / 1e6:.1f} MB")
    print(
        f"per region sum:    {sum(r[1] for r in regions if r[0] in mapbox_region_ids)} packs, "
        f"{sum(r[2] for r in regions if r[0] in mapbox_region_ids) / 1e6:.1f} MB"
    )
    missing = sorted(mapbox_region_ids - region_names)
    report("ERROR", "Mapbox area without a tile store group: the schema or region naming changed", missing)
    # The download estimate reads a pack's zoom as level >> 8 (DefaultMapboxTileStoreUsageReader)
    undecodable = [
        f"level={level} {x}/{y}"
        for level, x, y in store.execute("select level, x, y from tiles where id in (select tile_id from group_tiles)")
        if not (0 <= x < 2 ** (level >> 8) and 0 <= y < 2 ** (level >> 8))
    ]
    report("ERROR", "tile pack outside its decoded zoom: the pack level encoding changed", undecodable)
    missing_resources = missing_hiking_resources(store, areas)
    report("ERROR", "hiking style pack without its style or TileJSON: no trails offline", missing_resources)
    return len(missing) + len(undecodable) + len(missing_resources)


def describe(row, now: int) -> str:
    url, z, x, y, etag, expires = row[:6]
    expires_in = (expires or 0) - now
    return f"{url.split('/{z}')[0]} {z}/{x}/{y} etag={etag} modified={row[8]} expires_in={expires_in}s"


def report(level: str, title: str, items: list) -> None:
    if not items:
        print(f"  ok    {title}: 0")
        return
    print(f"  {level:<5} {title}: {len(items)}")
    for item in items[:SAMPLE_COUNT]:
        print(f"          {item}")
    if len(items) > SAMPLE_COUNT:
        print(f"          … {len(items) - SAMPLE_COUNT} more")


if __name__ == "__main__":
    sys.exit(main())
