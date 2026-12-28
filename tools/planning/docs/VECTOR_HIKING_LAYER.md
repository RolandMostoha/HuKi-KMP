# Vector hiking layer (HuKi-Tiles)

The hiking overlay is our own vector tileset built from OpenStreetMap, in the look of the turistautak.openstreetmap.hu
(tt) raster layer it replaced: same trails, same jel sign stacks. Builder: the private `HuKi-Tiles` repo.

## Status (2026-12-22)

- All of Hungary, Geofabrik 2026-12-21, z5–14 (overzoomed past 14), 33.5 MB as MBTiles.
- Matches tt: 49,108 tt signs checked, no tt jel missing, no unexplained extra lines. The remaining gaps are OSM edits
  made after tt's last render (2026-10-22, from older data still).
- Hosted on Mapbox (MTS): the app reads `mapbox://roland-mostoha.huki-hiking-v1` (prod, first built 2026-12-23).
- Drawn on Android and iOS (`HikingVectorStyle`, `HikingVectorLayer`, `HikingVectorMapContent`), provider "HuKi-Tiles".

## Data rules (what tt draws)

- Relations `type=route` with a `jel` tag: `route=hiking / foot / mtb`, plus routes tagged on a single way.
  `jel` lives on relations only. First letter = colour: `k` blue, `p` red, `s` yellow, `z` green, `l` purple, `t` black.
- Lines: hiking and MTB ways; MTB (`route=mtb` only, never `bicycle`) drawn dashed. Horse ways: signs only, no line.
- Per zoom: `iwn` / `nwn` from z5, `rwn` / `rcn` from z6, everything from z11. At z10 only plain bars `k` `p` `s` `z`
  and `lm`, `smz`, `ste` get signs (`LOW_ICON_JELS`).
- Left out on purpose: EuroVelo (`ev*`) signs (bike overlay shows them), stamp points (outdated in OSM, the OKT
  feature shows them), the 6 Őrség MTB pieces with no `route=mtb` in OSM.
- Kept on purpose, unlike tt: `t`, `zb` and short spurs (`keml`, `kpec`, `ktmp`, `psziv`, `spec`, `zl`), signed on the
  ground. Trails past the border continue a short strip into Austria / Slovakia.
- Shared ways: one line in the top-priority route's colour, the sign stack lists the rest (no stripes).

## Tiles

- Layer `trails`: each way twice, a ≤z10 copy and a z11+ copy that adds `rids` (`;id;id;`) and `routes` (JSON: id,
  jel, name, ref, network, route, `km`, or `partial: true` for routes with ways outside Hungary, no `km`).
- Layer `icons`: points with `z`, `jel`, `stack` (`jel-stack:k;p`), `hiking`, `rank`. One precomputed sign set per
  zoom 8–18 (spacing `ICON_SPACING_PX` 170, short chains from z12), no runtime collision tuning needed.
- Sign stacks are drawn on demand from `JelSymbol` icons on the style-image-missing callback, one image per stack.

## Build and publish (HuKi-Tiles)

- Build: Geofabrik `hungary-latest.osm.pbf` → `build_geojson.py` (`--format mts` for Mapbox; the default
  tippecanoe output, command in its docstring, is for the local compare page).
- Check: `compare_country.py` against tt (only needed when the rules change), `compare_mts.py` published tileset vs
  the local build.
- Publish: `publish_mts.py --target dev|prod` (upload sources, recipe `recipes/hungary_hiking.json`, create / update,
  publish, poll). Secret token with `tilesets:read/write/list` in the gitignored `.env`, never in the app.
- Tileset ids: `huki-hiking-v1` (app) and `huki-hiking-v1-dev`. A publish replaces the data in place; only a breaking
  schema change (layer / attribute renamed) gets a new `v2` tileset next to v1, so older app versions keep working.
- Cost: one Hungary job = 6.06 CU. Free tier: 20 CU, 10 GB upload and 750 tileset-days a month, so a monthly
  prod run plus occasional dev runs stay free. Tiles are cached on device with `max-age=43200` + ETag.

## App

- Dark mode: the dark Outdoors LUT grades image pixels too and images can't opt out. Signs are painted through the
  inverse LUT (`OutdoorsDarkImageGrading`, `jel-stack-dark:` ids) and the LUT passes pure ink colours through, so
  signs keep their colours. Lines opt out with `line-color-use-theme: none`. Casing: white, near-black on dark maps.
- The tt tile cache is not cleared: Mapbox can only wipe the whole cache (offline loss); old tt tiles age out by LRU.
- Offline: downloaded into its own Mapbox region through a one-source style (`HikingOfflineStyle`), 6 packs · 2 MB for
  OKT-15 (22.6 km). Why a style and not the bare tileset: [OFFLINE_MAPS.md](../../docs/OFFLINE_MAPS.md#workarounds).

- "Bike routes" (`HikingLayerSettings.showMtbRoutes`, on by default) is filters only. Off: no dashes, MTB-only ways
  have no line, highlight or tap, signs with nothing but `MTB_JELS` (`*mtb`, `shor`, `bfk`) are hidden. Stacks mixed with other
  jels keep their MTB sign, and the trail sheet of a shared way still lists its MTB routes. A new MTB-only jel in OSM
  has to be added to `MTB_JELS`.

## To do

- 18. Monthly rebuild: local cron, then a GitHub Action (`schedule` + `workflow_dispatch`, token as repo secret):
  Geofabrik → build → `publish_mts.py --target prod`.
- 19. Tappable trails: info window with every route of the tapped lines (`routes`), each once by `id`, highlight by
  `rids`. Kéktúra is in OSM twice (section + whole trail): show the shortest per jel + ref. Horse ways have no line.
  Partial routes show "continues abroad" / "külföldön folytatódik" instead of a length.
  Taps and the highlight work from z11 (`ROUTES_MIN_ZOOM`), by design: `rids` /
  `routes` are on the z11+ copy of each way. Lower would split the merged low-zoom lines; "Open as GPX" shows a whole
  route.
- 22. AGENTS.md chores for the info window: tests, Maestro, dark mode, offline, translations, a11y labels.
- 26. Hiking layer settings in a sub-sheet of the layer settings panel (`tools/planning/img_6.png`), style-only:
  line width, sign size, route colours by jel (a shared way takes the top route's colour, already the tiles'
  `colour`). Saved in DataStore user preferences, like the label scale and tile scale.
- Android: check that signs never stay missing after overlay / dark mode switches (the image-missing listener
  restarts with them).
- 23. Write down the tt rules and compare tools in HuKi-Tiles' README.
- 24. Geofabrik in the `Licence` enum and README. The Turistautak licence entry stays, as respect to tt.
- 25. Email the tt maintainers: HuKi traffic moves off their server, thanks.
