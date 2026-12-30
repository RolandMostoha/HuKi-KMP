# Offline maps

The map area around a GPX track, or a hand-drawn one, downloaded for the layers on the map. Test scenarios:
[Manual QA](#manual-qa). Open tasks and ideas:
[PLANNING.md](../planning/PLANNING.md#feature-offline-maps).

## Decisions

- **Two download paths.** Mapbox layers (Outdoors, Standard, Satellite, hiking trails) use Mapbox's `TileStore`. Raster
  layers (Freemap, cycling, TuHu, OpenTopo) use our own downloader and tile store: Mapbox has no public API to put
  other servers' tiles into its storage.
- **A layer is downloadable by its `OfflinePolicy` alone.** Mapnik is `PROHIBITED` and listed as online only, never
  silently skipped.
- **Area**: every tile within 1.5 km of the track, not its bounding box. Mapbox gets the same cover as zoom 13 squares,
  so its base map reaches a bit further than the raster layers.
- **Raster stops at zoom 17**: each level is 4× the tiles of the one before. Zoom 18+ is drawn enlarged.
- **Raster tiles are files with a Room index**, because Mapbox can draw `file://` URLs but not a database. Not in the
  caches folder, which the OS may purge, and left out of backups. Fully transparent tiles get a row but no file.
- **The network source stays as it was**, for users who never download. Stored tiles are a second `file://` source above
  it, and the interceptor answers the network one with an empty tile: semi-transparent tiles drawn twice look bolder.
  - Accepted: tiles cached online *before* a download are drawn twice until their 14-day cache expires. 3–9% of the
    pixels change, not visible by eye.
  - Rejected: `CustomRasterSource`. It works on both platforms, but takes over Mapbox's caching for every user.
- **File order**: the tile file first, then its row, so a row never points at a missing file.
- **Areas share tiles and packs.** Deleting one frees only what no other area needs. Downloads are never deleted
  automatically: a hiker may rely on one.
- **GPX areas keep the path from the file's origin folder** (`external/track.gpx`): iOS moves the app's data container on
  every update.
- **Foreground only.** No extra permission or Play Console declaration. The download stops when the app leaves the
  foreground and goes on when it returns. After a kill it only continues on Resume or Retry, as the user may be on mobile
  data by then: the launch banner opens the area paused.

## Limits

| Limit                    | Value                                         | Checked                                                         |
|--------------------------|-----------------------------------------------|-----------------------------------------------------------------|
| Area, Mapbox layers only | 1,000 km², ~330 km of track (`OfflineLimits`) | While drawing; a track's corridor when its sheet opens          |
| Area with a raster layer | 300 km², ~100 km of track (`OfflineLimits`)   | While drawing; a track's corridor when its sheet opens          |
| Smallest drawn area      | 1 km² (`OfflineLimits`)                       | While drawing                                                   |
| Raster tiles per layer   | 11,500 (`OfflineLimits`)                      | Before the download, exact                                      |
| Mapbox packs per device  | 750, set by Mapbox (`OfflineStorage`)         | Before the download, counted on the device; Mapbox stops it too |
| Free storage             | Estimated size + 100 MB (`OfflineLimits`)     | Before the download                                             |

- Drawn areas and GPX tracks have the same km² limits. The full OKT (3,173 km²) can't be downloaded in one piece.
- The tile count is a safety net for the volunteer-run tile servers: 300 km² stays under it (`OfflineLimitsTest`).
- Mapbox pricing (checked 2026-12-28): offline downloads are
  [included in the monthly active users](https://docs.mapbox.com/help/dive-deeper/mobile-offline/), free up to 25,000 a
  month. Only the legacy v9 SDK billed them as tile requests. The docs describe no paid way to raise the 750.
- The strictest selected layer caps the area: one raster layer is enough for 300 km².
- 1,000 km² of Outdoors and hiking trails takes ~110 packs, so about six such areas fit on a device.
- 750 packs are about 2,800 km² of Outdoors, 1,300 km² of Standard or 830 km² of all three styles.

## Raster downloader

- 4 parallel requests per layer. A tile gets 3 attempts with 2 s and 4 s waits, then counts as failed. Stored tiles are
  skipped, so every download is resumable.
- 429 and 403 stop the layer at once: tile servers block by app, and a block would hit every user's online map.
- Some servers refuse with a 200 and a "blocked" image. `PlaceholderTileDetector`: the same bytes for 8 tiles are only
  suspect, as water and forest repeat too. The tile's zoom 8 ancestor decides: the same image means refused.
- No backoff on 5xx: a server that stays down gets ~2 requests/s for the whole list. Deferred until the analytics show
  it matters.

## Analytics

Reported by `OfflineDownloadReporter`, so downloads that end after their sheet closed count too. Never track names or
coordinates.

| Event                                    | Metrics                                 | Answers                          |
|------------------------------------------|-----------------------------------------|----------------------------------|
| `offline_download_<outcome>_<origin>`    | `size_mb`, `duration_s`, `failed_tiles` | Success rate, size, speed        |
| `offline_layer_<layer>_<layer_outcome>`  | `tiles`, `failed_tiles`                 | Failures and refusals per server |
| `offline_limit_hit_<limit>`              | –                                       | Whether users reach the limits   |

- `duration_s` includes pauses. A download the app was killed during is never reported.
- For `mapbox` and `hiking`, `tiles` counts tile packs.
- Crashlytics: a non-fatal `OfflineTileServerException` for every refused or rate limited layer.

## Download size by example

1.5 km corridor around the track. Raster layers: zoom 8–17. Mapbox: zoom 0–16 over the corridor's zoom 13 squares.

|                               | Pilis probe, 6 km  | OKT-01 Írott-kő – Sárvár, 71.5 km | Full OKT, 1,177 km      |
|-------------------------------|--------------------|-----------------------------------|-------------------------|
| Area, raster layers           | 28 km²             | 209 km²                           | 3,173 km²               |
| Area, Mapbox                  | 76 km²             | 384 km²                           | 6,111 km²               |
| Freemap @2x                   | 929 tiles · 4 MB   | 6,757 tiles · 15 MB               | 103,475 tiles · ~230 MB |
| Cycling                       | 930 tiles · 0.2 MB | 6,759 tiles · 2 MB                | 103,490 tiles · ~35 MB  |
| TuHu                          | 930 tiles · 18 MB  | 6,759 tiles · 59 MB               | 103,490 tiles · ~900 MB |
| OpenTopo                      | 930 tiles · 12 MB  | 6,759 tiles · 47 MB               | 103,490 tiles · ~720 MB |
| Outdoors (Mapbox)             | ~15 packs · ~30 MB | ~98 packs · ~145 MB               | ~560 packs              |
| Standard (Mapbox)             | –                  | ~215 packs · ~195 MB              | ❌                      |
| Satellite (Mapbox, +Standard) | –                  | +33 packs · +350 MB               | ❌                      |

- Hiking overlay (Mapbox tileset, zoom 5–14): 6 packs · 2 MB for OKT-15 (22.6 km, 66 km²), next to Outdoors' 32 packs ·
  80 MB. Full OKT: ~80 packs, counted.
- Sizes before a download are calculated on the device: missing tiles or packs × their average size. Mapbox's
  `estimateTileRegion` asks its servers about every pack: 15–60 s for 900 km², and its error margin stays infinite until
  ~85% is done, so its timeout options don't help.
- `mapboxPackLevels` has every layer's packs per zoom and their average size, read from the tile store after downloading
  four squares (2026-12-28). Pack counts are exact, as the region's zoom 13 squares are inset by 1%: Mapbox also
  downloads packs a region only touches (24 of 67 for a 989 km² area).
- Sizes lean high in the countryside: 900 km² of Outdoors shows ~90 MB for 70–80 MB, 60 MB of it the zoom 0 and 6 packs
  all areas share. Around Budapest it takes 138 MB.
- Measured: Pilis raster, OKT-01. Estimated (`~`): Pilis Mapbox, the full OKT (tile counts exact, sizes scaled from
  OKT-01). ❌ = over the 750 Mapbox tile packs per device.
- Tile size varies by terrain: Pilis TuHu tiles are 2× the size of OKT-01's.
- OKT-01 with every layer: 11.5 min, ~980 MB on disk, 346 of the 750 packs.

## Key findings

- **No refusals.** Up to 6,759 tiles per layer: no 403, 429 or placeholder tiles from any server. OpenTopo answered 51
  z17 requests with 503 (busy); all succeeded on retry.
- **Mapbox tile packs are the real limit**, not bytes. Standard costs ~2× Outdoors: its 3D, indoor and landmark
  tilesets count as packs with almost no data. One 70 km section with all 3 styles takes 46% of the budget.
- **Raster disk use is ~2× the download**: one file per tile, 4 KB minimum per file.
- **Offline rendering** (airplane mode): every downloadable layer draws inside the corridor. Outside it Outdoors shows
  only enlarged low-zoom data; at zoom 8–9 one stored tile covers 80–160 km, so trails show far beyond the corridor.
- **Offline Mapbox needs no online step**: with the ambient cache deleted, Outdoors, Standard and Satellite render
  labels and POIs from the download alone. The first offline load of Standard takes a few seconds to draw its labels.
- **Probe only**: with several Mapbox styles in one download, the progress bytes count their shared region once per
  style. The app downloads one style at a time.
- **Test offline in airplane mode only**: Mapbox's `OfflineSwitch` fails requests before the interceptor sees them.

## User-Agent

- Tile servers block by User-Agent: HuKi sends one for all users, so a block breaks the layer for everyone.
- OSMF requires a "distinct, stable User-Agent" and forbids randomising it: no random per-device User-Agent.
- Downloads send a separate, stable `HuKi-O/<version> (<platform>; +https://huki.hu)` User-Agent
  (`TileUserAgentPolicy.offlineUserAgent`), so an operator can throttle downloads without breaking the online map.

## Running the probe

```
# Small Pilis corridor, every raster layer variant
adb shell am start -n hu.mostoha.mobile.android.huki.debug/hu.mostoha.mobile.kmp.huki.MainActivity \
  --ez skipWhatsNew true --ez offlineTileProbe true
# A GPX with every layer (Mapbox too); the file must be readable by the app, e.g. its cache folder
adb shell am start -n hu.mostoha.mobile.android.huki.debug/hu.mostoha.mobile.kmp.huki.MainActivity \
  --ez skipWhatsNew true --ez offlineTileProbe true --es offlineTileProbeGpx /data/user/0/<package>/cache/<file>.gpx
adb logcat -s HuKi | grep TileProbe
```

Each run deletes every offline area and clears Mapbox's cache first. Debug builds, Android only.

### Largest download per layer

`tools/scripts/android_offline_max_download_test.sh` downloads the largest allowed square around Dobogókő for one layer
at a time, from an empty store. A smoke test of the tile servers before a release: each raster server gets ~9,750
requests per run. It needs a device without offline areas, as it deletes them, and prints this table:

| Layer         | Area      | Stored      | Failed | Downloaded | On disk | Time  |
|---------------|-----------|-------------|--------|------------|---------|-------|
| Hiking trails | 1,000 km² | 11 packs    | 0      | 3 MB       | 18 MB   | 0:02  |
| Outdoors      | 1,000 km² | 84 packs    | 0      | 101 MB     | 112 MB  | 0:17  |
| Standard      | 1,000 km² | 313 packs   | 0      | 199 MB     | 212 MB  | 0:29  |
| Satellite     | 1,000 km² | 99 packs    | 0      | 716 MB     | 716 MB  | 1:41  |
| Cycling       | 300 km²   | 9,751 tiles | 0      | 2 MB       | 17 MB   | 2:39  |
| TuHu          | 300 km²   | 9,751 tiles | 0      | 158 MB     | 230 MB  | 2:57  |
| OpenTopo      | 300 km²   | 9,751 tiles | 0      | 120 MB     | 192 MB  | 2:58  |
| Freemap       | 300 km²   | 9,750 tiles | 0      | 34 MB      | 73 MB   | ~5:00 |

Measured 2026-12-30 on the emulator with the Mac's connection; every raster request was answered with 200. Freemap is
slower because its server renders part of the tiles on request.

## Tile serving

```
                            Mapbox map: one request per tile
                                          │
           ┌──────────────────────────────┴──────────────────────────────┐
           ▼                                                             ▼
  VECTOR layers                                        RASTER layers: overlays (Freemap, cycling),
  Outdoors · Standard · Satellite · hiking             raster base maps (TuHu, Mapnik, OpenTopo).
           │                                           Two sources in one slot:
           ▼                                                     │
  Mapbox TileStore: downloaded region?           ┌───────────────┴───────────────┐
     │ yes → drawn from it (offline too)         ▼                               ▼
     │ no                                  ① network source                 ② file:// source
     ▼                                        https://…/{z}/{x}/{y}           only while the layer has
  Mapbox tile cache → network                         │                       stored tiles (StoredTileIndex)
                                                      ▼                               │
                                              Mapbox tile cache (map_data.db)         ▼
                                                 ├─ fresh   → drawn, no request  offline_tiles/<layer>/{z}/{x}/{y}
                                                 └─ stale / missing                │ file        → drawn
                                                      │                            │ no file     → nothing
                                                      ▼                            │   (empty tiles: row only)
                                              TileHttpInterceptor.onRequest        │ zoom > 17   → zoom 17 tile
                                              (Android: always · iOS: online only)     enlarged
                                                      │
                                              stored (or its zoom 17 ancestor)?
                                                yes ──┴── no
                                                 │         │
                                                 ▼         ▼
                                           placeholder   own ETag in If-None-Match? → drop the
                                           206 B PNG     conditional headers; + HuKi User-Agent
                                           max-age 30 s         │
                                           ETag "huki-          ▼
                                           offline-empty"  tile server → onResponse: overlay 200 / 304
                                                 │         without a server lifetime → max-age 14 days
                                                 └──────────────┬──────────────┘
                                                                ▼
                                                  written to the Mapbox tile cache, drawn
```

- **Offline**: Android still reaches the interceptor (stored → placeholder, others fail); iOS never does, so it draws
  only what is cached (a cached placeholder included) plus source ②; vector layers draw from their TileStore region.
- **Delete**: `StoredTileIndex` reloads (at most every 2 s) and source ② goes away; cached placeholders expire within
  30 seconds and revalidate with the placeholder's own ETag, so the server sends the real tile.
- **Download**: GPX → corridor tile cover (1.5 km, zoom 8–17) → vector: TileStore region (zoom 0–16), raster:
  `RasterTileDownloader` → `OfflineTileStore` (files + Room index) → `StoredTileIndex` reloads.

## Workarounds

Each one relies on Mapbox behaviour we don't control. Re-check them after a Mapbox upgrade.

| Workaround                                                                                                                        | Relies on                                                                                                                                                                            | Fails as                                                                                       | Guarded by                                                                                               |
|-----------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------|
| The hiking tileset is downloaded as a style (`HikingOfflineStyle`), whose `https://huki.hu/offline/…` URL the interceptor answers | Offline, Mapbox reads tile packs only through the tileset's TileJSON. A tileset without a style leaves it in the map cache, a style pack keeps it; `asset://` styles can't be packed | No trails offline after clearing the map cache, or the hiking download fails                   | `HikingOfflineStyleTest`, QA O-8                                                                         |
| Placeholder tile for stored tiles on the network source                                                                           | Mapbox caches the interceptor's answer like a server response                                                                                                                        | Double-drawn, bolder trails (no placeholder) or a blank square (placeholder outlives its tile) | `EmptyTileResponseTest`, cache audit, QA O-1…O-4                                                         |
| Placeholder has its own ETag + 1970 `Last-Modified`                                                                               | Android Mapbox keeps a cached tile's old validators when a response has none                                                                                                         | Blank square for 14 days after deleting an area (2026-12-19 bug)                               | `EmptyTileResponseTest`, cache audit ("server validators")                                               |
| Placeholder lifetime 30 seconds                                                                                                   | Mapbox revalidates expired tiles when they are viewed                                                                                                                                | A deleted area's tiles stay blank longer                                                       | QA O-3                                                                                                   |
| iOS offline draws cached placeholders                                                                                             | iOS never calls the interceptor offline                                                                                                                                              | Stored tiles drawn twice offline on iOS                                                        | QA O-6                                                                                                   |
| Overlay tiles get a 14-day lifetime (also on 304)                                                                                 | Servers send `no-cache` or nothing                                                                                                                                                   | Any wrong cached tile (block page, placeholder) stays 14 days                                  | `OverlayTileCachePolicyTest`, cache audit                                                                |
| Deeper than zoom 17 counts as stored if the zoom 17 ancestor is                                                                   | Mapbox enlarges source ②'s zoom 17 tiles                                                                                                                                             | Network tile drawn over the enlarged stored one, or a blank tile                               | `DefaultStoredTileIndexTest`, QA O-5                                                                     |
| Stored-empty tiles get no file                                                                                                    | Mapbox treats a missing `file://` tile as empty                                                                                                                                      | — (a missing *non-empty* file is blank: cache audit)                                           | Cache audit ("stored tile without its file")                                                             |
| Storage card totals read Mapbox's `tile_store/metadata.db`                                                                        | Its internal schema (`tiles`, `group_tiles`, `resources`, `group_resources`); the public API counts the shared low zoom packs once per region (~2.7× too much)                       | Storage card hidden (non-fatal logged)                                                         | `DefaultMapboxTileStoreUsageReaderTest`, cache audit ("Mapbox tile store")                               |
| The reader opens only a copy of `metadata.db` + `-wal`, never the live file | Mapbox links its own SQLite: two SQLite copies in one process on the same file drop each other's locks | Mapbox crashes with a SIGBUS, mostly during Delete all (iOS 1.9 build 16, 2026-12-30), or its database corrupts | `DefaultMapboxTileStoreUsageReaderTest` (repeated reads during writes) |
| Download estimate leaves out stored packs: a pack's zoom is its `level >> 8`, its tilesets those of areas of the same style       | Mapbox's pack `level` encoding; the estimate would count them again                                                                                                                  | Estimate too high (encoding check fails) or too low                                            | `DefaultOfflineSizeEstimatorTest`, `DefaultMapboxTileStoreUsageReaderTest`, cache audit ("decoded zoom") |
| Deleting a region clears the TileStore's ambient cache                                                                            | `removeTileRegion` only moves a region's tiles to the ambient cache (up to 1 GB); `clearAmbientCache` frees those no other region uses, and the vector tiles cached online           | Deleted areas keep their disk space (2026-12-22: 278 MB after Delete all)                      | `DefaultMapboxOfflineDownloaderTest`, QA: `tile_store` size after a delete                               |
| Area row deleted last                                                                                                             | `areas` emits on the row delete and the storage card reads storage then                                                                                                              | Stale storage card; an interrupted delete hides leftover files                                 | `DefaultOfflineRepositoryTest`                                                                           |

### Leftovers

On every app start `OfflineRepository.deleteLeftovers()` removes the Mapbox regions and raster tile files that belong to
no area. They appear when the database is reset (an older build over a newer one wipes it) or the app is killed mid-save;
nothing in the app lists them, but they take space and count towards the 750 packs.

## Cache audit

Compares the offline store with Mapbox's tile cache from copies of the app's files, and exits with 1 when it finds a
tile the map leaves blank. Debug builds only (`run-as`); run it after every offline QA scenario.

```
./tools/scripts/android_offline_cache_audit.sh [device-serial] [package]
./tools/scripts/ios_offline_cache_audit.sh [simulator-udid]
```

## Manual QA

Scenarios that catch what unit tests can't: bugs that depend on time, on the order of actions, and on Mapbox's
cache. How tiles are served: [Tile serving](#tile-serving); what the scenarios guard: [Workarounds](#workarounds).

### Setup

- Debug build, on Android (Pixel 10 emulator or a phone) and iOS (iPhone 17 Pro Max simulator, plus a real iPhone
  for anything offline: the simulator shares the Mac's network).
- GPX fixtures: `android_upload_test_gpx_files.sh` / `ios_upload_test_gpx_files.sh`. Pilis: `gpx_test_with_comments.gpx`.
- Hiking overlay on. The hiking layer is vector: use Freemap trails (~4 MB) for the scenarios about raster tiles
  (placeholders, the 1 minute waits, bolder trails), and the hiking layer (~2 MB) for the others.
- **After every scenario** run the cache audit and expect `Result: OK`:
  `tools/scripts/android_offline_cache_audit.sh` / `tools/scripts/ios_offline_cache_audit.sh`.
- Blank-square check: the hiking trails draw at **every** zoom from 8 to 19 over the area, with no square gaps and no
  visibly bolder (double-drawn) trails at the tile edges.
- **Wait** means real time: 30 seconds is the placeholder lifetime. Don't skip the waits, they are what find the bugs.

### Lifecycle

| ID  | Scenario                           | Steps                                              | Expected                                                                                |
|-----|------------------------------------|----------------------------------------------------|-----------------------------------------------------------------------------------------|
| L-1 | Download                           | GPX Details → Download the area → Done             | Finished sheet, area listed under Offline areas with size, tiles, vector packs and date |
| L-2 | Download while viewing             | Download, then zoom 8 → 19 over the area           | No gaps, no bolder trails, sharp up to 17 and enlarged beyond                           |
| L-3 | Delete                             | L-1, view every zoom level, Offline areas → Delete | Storage card drops to the remaining areas **at once**; list empty                       |
| L-4 | Delete, revisit after the lifetime | L-3, **wait 1 min**, view every zoom level again   | Trails draw everywhere; audit: no placeholders left for the area                        |
| L-5 | Delete, revisit at once            | L-3, view at once                                  | Gaps allowed for up to 30 s,  gone after; audit: no ERROR                               |
| L-6 | Re-download                        | L-3, download the same GPX again                   | Downloads again, no "already downloaded" state left over                                |
| L-7 | Open                               | Offline areas → row → Open                         | Map shows the area with the finished download sheet                                     |
| L-8 | GPX removed                        | Download, delete the GPX file from GPX Collection  | Area still listed and drawn; Open is missing, Delete works                              |
| L-9 | GPX renamed                        | Download, rename the GPX file in GPX Collection    | Area takes the new name (its own name stays), Open and the downloaded state still work  |

### Several areas

| ID  | Scenario          | Steps                                                          | Expected                                                                     |
|-----|-------------------|----------------------------------------------------------------|------------------------------------------------------------------------------|
| M-1 | Overlapping areas | Download two GPX with a shared section (or the same one twice) | Both listed; shared tiles count per area, once in the storage card           |
| M-2 | Delete one of two | M-1, delete one, **wait 1 min**, view the shared section       | Still drawn from the remaining area (offline too); audit OK                  |
| M-3 | Delete the other  | M-2, delete the second, **wait 1 min**, view                   | Network tiles everywhere, storage card at 0                                  |
| M-4 | Many areas        | 5+ areas across Hungary, pan between them at zoom 8–12         | No gaps between or inside areas; low zooms draw trails outside the corridors |

### Offline

Real airplane mode only: Mapbox's `OfflineSwitch` is not a faithful stand-in.

| ID  | Scenario                      | Steps                                                                             | Expected                                                                                                                        |
|-----|-------------------------------|-----------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------|
| O-1 | Offline inside the area       | L-1, airplane mode, kill + reopen the app, zoom 8 → 19                            | Trails and Outdoors draw inside the corridor                                                                                    |
| O-2 | Offline outside the area      | O-1, pan out of the corridor                                                      | Cached or empty tiles only; no crash, no endless loading                                                                        |
| O-3 | Delete while offline          | O-1, delete the area, go online, **wait 1 min**, view                             | Trails return; audit OK                                                                                                         |
| O-4 | Download while offline        | Airplane mode, try to download                                                    | Download blocked with the offline message                                                                                       |
| O-5 | Deep zoom offline             | O-1 at zoom 18–19                                                                 | Enlarged zoom 17 tiles, no blank tiles                                                                                          |
| O-6 | iOS offline after browsing    | iPhone: browse the area online, download, airplane mode, reopen                   | No bolder (double-drawn) trails                                                                                                 |
| O-7 | Connection drops mid-download | Start a download, airplane mode halfway, then online                              | Area incomplete, resumes or offers retry; no half-drawn blank tiles                                                             |
| O-8 | Only the download draws       | L-1, airplane mode + Wi-Fi off, Settings → Clear map cache, kill + reopen the app | Inside the area: full detail, hiking trails included; zoomed in outside it: blank. Low zoom (8–9) may reach far beyond the area |

### Interruptions

| ID  | Scenario                      | Steps                                                | Expected                                                                                                                              |
|-----|-------------------------------|------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------|
| I-1 | Kill during download          | Start a download, swipe the app away, reopen         | Area listed as incomplete, can be resumed or deleted; the banner's tap opens its download sheet paused (several areas: Offline areas) |
| I-2 | Process death during download | `android_trigger_state_restoration.sh` mid-download  | Same as I-1, no crash                                                                                                                 |
| I-3 | Kill right after delete       | Delete, kill the app at once, reopen                 | Area gone, or still listed and deletable; audit: no leftover files                                                                    |
| I-4 | Delete during download        | Start a download, delete the area from Offline areas | Download stops, nothing left behind (audit)                                                                                           |

### Layers and settings

| ID  | Scenario                | Steps                                                                    | Expected                                            |
|-----|-------------------------|--------------------------------------------------------------------------|-----------------------------------------------------|
| S-1 | Tile scale              | Download, Layer settings → Large tiles, view the area online and offline | Trails draw in both sizes, no gaps or bolder trails |
| S-2 | Switch base map         | Download Outdoors + hiking, switch to TuHu / Satellite and back          | Each layer draws, none blank over the area          |
| S-3 | Hiking layer off and on | Hide and show the overlay over a downloaded area                         | Draws again without gaps                            |
| S-4 | Dark mode               | Repeat L-2 in dark mode                                                  | Same result, highlighted area readable              |
| S-5 | Wide window             | Tablet / foldable: Offline areas from the menu dialog, Open              | Opens on the map in the side panel layout           |

### Limits and errors

| ID  | Scenario          | Steps                                                                          | Expected                                     |
|-----|-------------------|--------------------------------------------------------------------------------|----------------------------------------------|
| E-1 | Vector pack limit | Download until the 750 vector packs are reached (hiking counts too)            | Blocked before it starts, Manage areas shown |
| E-2 | Low storage       | Fill the device (emulator) to < 100 MB, download                               | Clear error, nothing half-written (audit)    |
| E-3 | Server refusal    | Force a 429 / 403 from the raster server (needs a debug switch, not built yet) | Layer marked failed, map online stays usable |
| E-4 | Long GPX track    | Open a track over ~100 km, download with a raster layer, then turn it off      | Too large for the layer, then downloadable   |

### After a Mapbox upgrade

Re-run L-2, L-4, M-2, O-1, O-6, O-8 on both platforms, then re-check every row of the
[workaround table](#workarounds).

- Run the cache audit on both platforms: its "Mapbox tile store" section runs the storage card's own query on Mapbox's
  internal `tile_store/metadata.db`. Any ERROR there means the schema changed: fix `DefaultMapboxTileStoreUsageReader`
  before the upgrade ships.
- Compare a new area's packs per zoom with `mapboxPackLevels`, for Outdoors, Standard, Satellite and hiking: if they
  changed, the sizes shown and the 750 pack check before a download are off.
- With two overlapping areas, the storage card's packs and size match the audit's "unique" line, not its "per region
  sum" line.
- Download an area next to an existing one of the same style: the sheet's estimate is close to what the storage card
  grows by, not the area's full region size.
