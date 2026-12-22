# Map Tile Cache

## How Mapbox caches

- Every viewed tile is saved on the device (up to 1 GB, least recently used deleted first).
- A cached tile is always shown first. Once expired, Mapbox re-checks it with the server when online:
  - It sends the tile's stored `ETag` with the request ("I have this version").
  - `304 Not Modified`: the cached tile is kept and gets a new expiry, no image is downloaded.
  - `200 OK`: the tile changed, the new one replaces it.
- Offline, cached tiles are shown even when expired.

## How Mapbox expects tile servers to work

- The server tells how long a tile stays fresh with a `Cache-Control: max-age` header.
- After that, the app asks "has it changed?" (ETag). The server answers "not modified" or sends the new tile.
- `outdoor.tiles.freemap.sk` sends `Cache-Control: no-cache`, so Mapbox would re-check every tile on every view.

## What we needed to do

- Mapbox base map: nothing, its servers send proper headers.
- TuHu base map (`map.turistautak.hu`): nothing, it sends `Cache-Control: max-age=21600` (6 hours).
- Mapnik base map (`tile.openstreetmap.org`): nothing, it sends `Cache-Control: max-age` (~1 day) with a week of `stale-while-revalidate`.
- OpenTopo base map (`tile.opentopomap.org`): nothing, it sends `Cache-Control: max-age=604800` (7 days).
- Bike routes layer (`tile.waymarkedtrails.org/cycling`): nothing, it sends `Expires` (3 hours).
- Hiking layer (HuKi-Tiles Mapbox tileset): nothing, Mapbox sends `Cache-Control: max-age=43200` (12 hours) with an `ETag`.
- Freemap trails layer (`outdoor.tiles.freemap.sk/o/hiking`): it sends `Cache-Control: no-cache`, which is replaced by 14 days
- Fix: `TileHttpInterceptor` (Android + iOS) adds `Cache-Control: max-age` of 14 days
  - A server lifetime wins: `Expires`, a non-zero `max-age` / `s-maxage` or `no-store`. Any other `Cache-Control` (`no-cache`, `must-revalidate`, `max-age=0`) is replaced.
