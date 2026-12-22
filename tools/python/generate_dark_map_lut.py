#!/usr/bin/env python3
"""Generate the dark-mode colour-grading LUT used by the Outdoors base layer.

Mapbox applies a LUT (lookup table) as a "colour theme" over a style, remapping every colour the
style draws. The classic Outdoors style has no night light preset, so this is how HuKi turns it
into a dark map.

The transform: invert lightness through a gamma curve (so paper-white fills drop into the shadows
while near-black labels stay bright), cut saturation, then tint everything towards a cool navy.

Run it to regenerate the constant in
`shared/src/commonMain/kotlin/hu/mostoha/mobile/kmp/huki/theme/OutdoorsColorTheme.kt`:

    python3 tools/python/generate_dark_map_lut.py

It prints the base64 PNG to stdout. The LUT is a 32x32x32 cube laid out as a 1024x32 image:
x = blue * 32 + red, y = green.

The LUT grades *every* layer the style draws, raster icon images included, and Mapbox has no
`icon-image-use-theme` to hold an image out of it. Overlay artwork that has to land on a specific
on-screen colour therefore ships a `-dark` variant painted in the colour that *grades into* the one
we want. Solve for it with:

    python3 tools/python/generate_dark_map_lut.py --solve '#6BBA6F'

The hiking layer's jel sign stacks are painted through an inverse table of the LUT in dark Outdoors,
`OutdoorsColorTheme.DARK_MAP_INVERSE_LUT_BASE64`. Regenerate it whenever the LUT changes with:

    python3 tools/python/generate_dark_map_lut.py --inverse-lut

`OutdoorsDarkStyle.kt` recolors a few style layers the same way; print its paint constants with:

    python3 tools/python/generate_dark_map_lut.py --outdoors-paints

Note the LUT cuts saturation to `SATURATION_SCALE`, so vivid targets are outside its output gamut
and the solver returns the closest reachable colour, printing both so the gap is visible.
"""

import base64
import struct
import sys
import zlib

SIZE = 32

# Tuning constants. Keep in sync with the doc comment in OutdoorsColorTheme.kt.
LIGHTNESS_FLOOR = 0.04
LIGHTNESS_RANGE = 0.86
LIGHTNESS_GAMMA = 1.6
SATURATION_SCALE = 0.35
TINT = (0.06, 0.09, 0.17)
TINT_AMOUNT = 0.22


def rgb_to_hsl(r, g, b):
    high, low = max(r, g, b), min(r, g, b)
    lightness = (high + low) / 2
    delta = high - low

    if delta == 0:
        return 0.0, 0.0, lightness

    saturation = delta / (1 - abs(2 * lightness - 1))

    if high == r:
        hue = 60 * (((g - b) / delta) % 6)
    elif high == g:
        hue = 60 * (((b - r) / delta) + 2)
    else:
        hue = 60 * (((r - g) / delta) + 4)

    return hue, saturation, lightness


def hsl_to_rgb(hue, saturation, lightness):
    c = (1 - abs(2 * lightness - 1)) * saturation
    x = c * (1 - abs((hue / 60) % 2 - 1))
    m = lightness - c / 2

    if hue < 60:
        r, g, b = c, x, 0
    elif hue < 120:
        r, g, b = x, c, 0
    elif hue < 180:
        r, g, b = 0, c, x
    elif hue < 240:
        r, g, b = 0, x, c
    elif hue < 300:
        r, g, b = x, 0, c
    else:
        r, g, b = c, 0, x

    return r + m, g + m, b + m


# Inverting lightness maps the basemap's light area fills (forest, land, water: l > 0.7) to dark,
# and its dark ink (label text, contour lines, road casings: l < 0.5) to light. Those two bands do
# not overlap, so lifting the dark end of the curve brightens everything drawn *on* the map without
# altering the terrain tone underneath it. That is what makes the labels readable: a plain
# inversion leaves them at a mid grey, well below the near-white Standard uses at night.
DARK_INK_PIVOT = 0.6
DARK_INK_TARGET = 0.95
DARK_INK_LIFT = 0.9
DARK_INK_TINT_RELIEF = 1.0


# Transit / POI labels and badges (hsl(230, 50%, 60%)) share their lightness with the green fills, so
# saturated non-green colours below the cap count as ink and land on a light, still coloured tone.
# The cap keeps water-shadow hsl(224, 79%, 69%) and the lighter fills dark.
COLORED_INK_MIN_LIGHTNESS = 0.60
COLORED_INK_MAX_LIGHTNESS = 0.68
COLORED_INK_MIN_SATURATION = 0.25
COLORED_INK_FULL_SATURATION = 0.40
COLORED_INK_GREEN_HUES = (60, 140)
COLORED_INK_GREEN_FEATHER = 15
COLORED_INK_TARGET = 0.76
COLORED_INK_SATURATION_SCALE = 0.6
# Pure ink: fully saturated mid-lightness colours pass through ungraded. The base style barely uses
# them, while overlay artwork (the hiking layer's jel signs) can't opt out of the theme and would
# otherwise lose its colours; painted through the inverse LUT it now lands on them exactly.
PURE_INK_MIN_SATURATION = 0.80
PURE_INK_FULL_SATURATION = 0.92
PURE_INK_LIGHTNESS = (0.18, 0.62)
PURE_INK_LIGHTNESS_FEATHER = 0.06


# POI and peak labels (hsl(340, 10%, 38%)) and the POI icon discs (about hsl(330, 9%, 50%)) are a
# pinkish grey too dull for the colored ink rule, so they landed on a mid grey that sinks into the
# lighter roads. Contours and buildings are the same grey at hue 50-60, so only this hue band lifts.
GREY_INK_HUES = (300, 20)
GREY_INK_HUE_FEATHER = 15
GREY_INK_MIN_SATURATION = 0.03
GREY_INK_MAX_LIGHTNESS = 0.52
GREY_INK_FADE_LIGHTNESS = 0.58


def smoothstep(edge0, edge1, x):
    t = max(0.0, min(1.0, (x - edge0) / (edge1 - edge0)))
    return t * t * (3 - 2 * t)


def colored_inkiness(hue, saturation, lightness):
    low, high = COLORED_INK_GREEN_HUES
    green = smoothstep(low - COLORED_INK_GREEN_FEATHER, low, hue) * (
        1 - smoothstep(high, high + COLORED_INK_GREEN_FEATHER, hue)
    )
    vivid = smoothstep(COLORED_INK_MIN_SATURATION, COLORED_INK_FULL_SATURATION, saturation)
    dark_enough = 1 - smoothstep(COLORED_INK_MIN_LIGHTNESS, COLORED_INK_MAX_LIGHTNESS, lightness)
    return (1 - green) * vivid * dark_enough


def grey_inkiness(hue, saturation, lightness):
    start, end = GREY_INK_HUES
    # The band wraps through 0: hues between its ends are outside it
    outside = 0 if hue >= start or hue <= end else min(hue - end, start - hue)
    in_band = 1 - smoothstep(0, GREY_INK_HUE_FEATHER, outside)
    tinted = smoothstep(0, GREY_INK_MIN_SATURATION, saturation)
    dark_enough = 1 - smoothstep(GREY_INK_MAX_LIGHTNESS, GREY_INK_FADE_LIGHTNESS, lightness)
    return in_band * tinted * dark_enough


def pure_inkiness(saturation, lightness):
    low, high = PURE_INK_LIGHTNESS
    in_band = smoothstep(low - PURE_INK_LIGHTNESS_FEATHER, low, lightness) * (
        1 - smoothstep(high, high + PURE_INK_LIGHTNESS_FEATHER, lightness)
    )
    return smoothstep(PURE_INK_MIN_SATURATION, PURE_INK_FULL_SATURATION, saturation) * in_band


def darken(r, g, b):
    graded = grade(r, g, b)
    hue, saturation, lightness = rgb_to_hsl(r, g, b)
    pure = pure_inkiness(saturation, lightness)
    return tuple(out * (1 - pure) + source * pure for out, source in zip(graded, (r, g, b)))


def grade(r, g, b):
    hue, saturation, lightness = rgb_to_hsl(r, g, b)

    # 1 for black input, falling to 0 at DARK_INK_PIVOT and above.
    inkiness = max(0.0, min(1.0, (DARK_INK_PIVOT - lightness) / DARK_INK_PIVOT))
    lift = DARK_INK_LIFT * inkiness

    # White always maps to LIGHTNESS_FLOOR whatever else happens, so the dark background the
    # basemap sits on is untouched by the lift.
    inverted = LIGHTNESS_FLOOR + pow(1 - lightness, LIGHTNESS_GAMMA) * LIGHTNESS_RANGE
    inverted = inverted * (1 - lift) + DARK_INK_TARGET * lift

    muted = saturation * SATURATION_SCALE
    tint_amount = TINT_AMOUNT * (1 - DARK_INK_TINT_RELIEF * inkiness)

    colored = max(colored_inkiness(hue, saturation, lightness), grey_inkiness(hue, saturation, lightness))
    inverted = max(inverted, inverted * (1 - colored) + COLORED_INK_TARGET * colored)
    muted = muted * (1 - colored) + saturation * COLORED_INK_SATURATION_SCALE * colored
    tint_amount *= 1 - colored

    out = hsl_to_rgb(hue, muted, inverted)

    return tuple(
        channel * (1 - tint_amount) + tint * tint_amount
        for channel, tint in zip(out, TINT)
    )


def build_lut():
    width, height = SIZE * SIZE, SIZE
    rows = []

    for g in range(height):
        row = bytearray()
        for b in range(SIZE):
            for r in range(SIZE):
                graded = darken(r / (SIZE - 1), g / (SIZE - 1), b / (SIZE - 1))
                row.extend(min(255, max(0, round(channel * 255))) for channel in graded)
        rows.append(row)

    return width, height, rows


def filter_row(row, previous):
    """Pick the PNG row filter with the smallest absolute sum, the standard heuristic.

    Without filtering the LUT's red ramp repeats 32 times per row and compresses badly (~80 KB);
    with it the payload drops to a few KB, which matters because the result is embedded as a
    Kotlin string constant (the JVM caps those at 64 KB).
    """
    candidates = []

    candidates.append((0, bytes(row)))

    sub = bytes((row[i] - (row[i - 3] if i >= 3 else 0)) & 0xFF for i in range(len(row)))
    candidates.append((1, sub))

    up = bytes((row[i] - previous[i]) & 0xFF for i in range(len(row)))
    candidates.append((2, up))

    paeth = bytearray()
    for i in range(len(row)):
        left = row[i - 3] if i >= 3 else 0
        above = previous[i]
        upper_left = previous[i - 3] if i >= 3 else 0
        estimate = left + above - upper_left
        da, db, dc = (
            abs(estimate - left),
            abs(estimate - above),
            abs(estimate - upper_left),
        )
        if da <= db and da <= dc:
            predictor = left
        elif db <= dc:
            predictor = above
        else:
            predictor = upper_left
        paeth.append((row[i] - predictor) & 0xFF)
    candidates.append((4, bytes(paeth)))

    def score(candidate):
        return sum(byte if byte < 128 else 256 - byte for byte in candidate[1])

    return min(candidates, key=score)


def encode_png(width, height, rows):
    raw = bytearray()
    previous = bytes(len(rows[0]))
    for row in rows:
        filter_type, filtered = filter_row(row, previous)
        raw.append(filter_type)
        raw.extend(filtered)
        previous = bytes(row)
    raw = bytes(raw)

    def chunk(tag, payload):
        data = tag + payload
        return struct.pack(">I", len(payload)) + data + struct.pack(">I", zlib.crc32(data))

    header = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)  # 8-bit truecolour RGB

    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", header)
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )


def parse_hex(value):
    value = value.lstrip("#")
    return tuple(int(value[i : i + 2], 16) / 255 for i in (0, 2, 4))


def format_hex(colour):
    return "#%02x%02x%02x" % tuple(min(255, max(0, round(c * 255))) for c in colour)


def solve(target):
    """Find the source colour that `darken` grades closest to `target`.

    A coarse sweep of the cube followed by a local refinement; the transform is smooth enough that
    the coarse winner is always in the right basin.
    """
    best = None

    def consider(r, g, b):
        nonlocal best
        graded = darken(r / 255, g / 255, b / 255)
        distance = sum((graded[i] - target[i]) ** 2 for i in range(3))
        if best is None or distance < best[0]:
            best = (distance, (r, g, b), graded)

    for r in range(0, 256, 4):
        for g in range(0, 256, 4):
            for b in range(0, 256, 4):
                consider(r, g, b)

    coarse = best[1]
    for r in range(max(0, coarse[0] - 5), min(256, coarse[0] + 6)):
        for g in range(max(0, coarse[1] - 5), min(256, coarse[1] + 6)):
            for b in range(max(0, coarse[2] - 5), min(256, coarse[2] + 6)):
                consider(r, g, b)

    return best[1], best[2]


INVERSE_SIZE = 17
INVERSE_SWEEP_STEP = 5


def build_inverse_lut():
    """For every colour of a 17^3 grid, the source colour `darken` grades closest to it.

    Images can't opt out of the colour theme, so the app paints its map icons through this table in
    dark Outdoors. One forward sweep of the cube, bucketed by graded colour, then each grid point takes
    the best source in its own and the neighbouring buckets; targets outside the LUT's gamut walk out
    to the nearest bucket that has one. Returns r, g, b bytes, blue fastest: ((r * 17) + g) * 17 + b.
    """
    cell = 255 / (INVERSE_SIZE - 1)
    buckets = {}
    for r in range(0, 256, INVERSE_SWEEP_STEP):
        for g in range(0, 256, INVERSE_SWEEP_STEP):
            for b in range(0, 256, INVERSE_SWEEP_STEP):
                graded = darken(r / 255, g / 255, b / 255)
                key = tuple(round(channel * 255 / cell) for channel in graded)
                buckets.setdefault(key, []).append(((r, g, b), graded))

    table = bytearray()
    for tr in range(INVERSE_SIZE):
        for tg in range(INVERSE_SIZE):
            for tb in range(INVERSE_SIZE):
                target = (tr * cell / 255, tg * cell / 255, tb * cell / 255)
                best = None
                radius = 1
                while best is None:
                    for dr in range(-radius, radius + 1):
                        for dg in range(-radius, radius + 1):
                            for db in range(-radius, radius + 1):
                                for source, graded in buckets.get((tr + dr, tg + dg, tb + db), ()):
                                    distance = sum((graded[i] - target[i]) ** 2 for i in range(3))
                                    if best is None or distance < best[0]:
                                        best = (distance, source)
                    radius += 1
                table.extend(best[1])
    return bytes(table)


# The colours OutdoorsDarkStyle.kt's paints render as; `--outdoors-paints` solves them into its constants.
OUTDOORS_DARK_TARGETS = {
    "ROAD_FILL": "#3d4047",
    "ROAD_FILL_MINOR": "#33363b",
    "ROAD_CASING": "#000000",
    "MOTORWAY": "#8a5e48",
    "TRUNK": "#7d6843",
    "PATH_CASING": "#6b6f77",
    "RAIL": "#80838a",
    "RAIL_LOW_ZOOM": "#4b504c",
    "WATER_LABEL": "#9fc6ea",
    "HILLSHADE_SHADOW": "#000000",
    "HILLSHADE_HIGHLIGHT": "#9a9ea6",
}


if __name__ == "__main__":
    if len(sys.argv) == 2 and sys.argv[1] == "--outdoors-paints":
        for name, target in OUTDOORS_DARK_TARGETS.items():
            source, _ = solve(parse_hex(target))
            print(f'    private const val {name} = "{format_hex(tuple(c / 255 for c in source))}"')
    elif len(sys.argv) == 2 and sys.argv[1] == "--inverse-lut":
        print(base64.b64encode(build_inverse_lut()).decode("ascii"))
    elif len(sys.argv) == 3 and sys.argv[1] == "--solve":
        wanted = parse_hex(sys.argv[2])
        source, graded = solve(wanted)
        source = tuple(channel / 255 for channel in source)
        print(f"paint {format_hex(source)} to render {format_hex(graded)} (asked for {format_hex(wanted)})")
    else:
        print(base64.b64encode(encode_png(*build_lut())).decode("ascii"))
