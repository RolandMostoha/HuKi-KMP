"""Frames raw Android tablet / foldable captures into Google's Pixel device frames on a HuKi store background.

Renders the whole Google Play tablet and foldable set (details: tools/screenshots/SCREENSHOTS.md):

    python3 tools/python/frame_play_screenshots.py <raw-dir> <out-dir>

<raw-dir> holds android_tablet/ and android_foldable/ as android_screenshot_scene.sh captures them. Needs Pillow,
Android Studio (its device frames) and the SF Pro Display font.
"""
import os
import re
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageOps

STUDIO = os.environ.get("ANDROID_STUDIO") or next(
    (str(p) for p in [Path.home() / "Applications/Android Studio.app", Path("/Applications/Android Studio.app")]
     if p.exists()), "")
ART = f"{STUDIO}/Contents/plugins/android/resources/device-art-resources"
FONT = "/Library/Fonts/SF-Pro-Display-Medium.otf"
ASSETS = Path(__file__).resolve().parents[1] / "assets"
WIDE_BG = ASSETS / "huki_app_store_wide_bg.png"
TALL_BG = ASSETS / "huki_app_store_bg_ipad_2048x2732.png"

# The phone screenshot titles, per scene
TITLES = {
    "EN": ["Hiking routes", "Navigation", "GPX Tracks", "Route Planner", "Destinations"],
    "HU": ["Túraútvonalak", "Navigáció", "GPX Útvonalak", "Útvonaltervező", "Kirándulóhelyek"],
}

def read_layout(device):
    text = open(f"{ART}/{device}/layout").read()
    display = re.search(r"display \{\s*width (\d+)\s*height (\d+)", text)
    offset = re.search(r"name device\s*x (\d+)\s*y (\d+)", text)
    return (int(display[1]), int(display[2])), (int(offset[1]), int(offset[2]))


def flattest_lines(img, start, end, horizontal):
    """Two well-separated lines (columns or rows) of the frame that change least from their neighbour."""
    px = img.load()
    length = img.height if horizontal else img.width
    costs = []
    for i in range(start, end):
        cost = 0
        for j in range(0, length, 4):
            a = px[i, j] if horizontal else px[j, i]
            b = px[i + 1, j] if horizontal else px[j, i + 1]
            cost += sum(abs(p - q) for p, q in zip(a, b))
        costs.append((cost, i))
    costs.sort()
    first = costs[0][1]
    second = next(i for _, i in costs if abs(i - first) > (end - start) // 4)
    return sorted([first, second])


def stretch(img, lines, extra, horizontal):
    """Grows img by `extra` px by repeating each given column (or row) about extra / len(lines) times."""
    shares = [extra // len(lines) + (1 if k < extra % len(lines) else 0) for k in range(len(lines))]
    w, h = img.size
    out = Image.new("RGBA", (w + extra, h) if horizontal else (w, h + extra), (0, 0, 0, 0))
    src = dst = 0
    for line, share in zip(lines, shares):
        box = (src, 0, line + 1, h) if horizontal else (0, src, w, line + 1)
        out.paste(img.crop(box), (dst, 0) if horizontal else (0, dst))
        dst += line + 1 - src
        strip = img.crop((line, 0, line + 1, h) if horizontal else (0, line, w, line + 1))
        for _ in range(share):
            out.paste(strip, (dst, 0) if horizontal else (0, dst))
            dst += 1
        src = line + 1
    out.paste(img.crop((src, 0, w, h) if horizontal else (0, src, w, h)), (dst, 0) if horizontal else (0, dst))
    return out


HAZEL = (24, 25, 26)


def darken(img):
    """Recolours a light bezel to a dark Hazel-like grey, keeping its shading; dark parts (camera) stay as they are."""
    r, g, b, a = img.split()
    lum = Image.merge("RGB", (r, g, b)).convert("L")
    # Light bezel pixels (about 200-255) map to a narrow dark range around HAZEL, keeping the edge highlights
    shade = lum.point(lambda v: max(0, min(255, 128 + (v - 230) * 2)))
    dark = Image.merge("RGB", [shade.point(lambda v, c=c: round(c * (0.75 + v / 512))) for c in HAZEL])
    light_mask = lum.point(lambda v: 255 if v > 170 else (0 if v < 120 else (v - 120) * 255 // 50))
    rgb = Image.composite(dark, Image.merge("RGB", (r, g, b)), light_mask)
    return Image.merge("RGBA", (*rgb.split(), a))


def framed_device(device, shot_path):
    dark = device.endswith(":dark")
    device = device.removesuffix(":dark")
    (dw, dh), (ox, oy) = read_layout(device)
    back = Image.open(f"{ART}/{device}/back.webp").convert("RGBA")
    corners = Image.open(f"{ART}/{device}/mask.webp").convert("RGBA")
    if dark:
        back, corners = darken(back), darken(corners)
    raw = Image.open(shot_path).convert("RGBA")
    # Widen (or heighten) the bezel so the screen matches the capture's aspect ratio instead of cropping it
    target_w = round(dh * raw.width / raw.height)
    target_h = round(dw * raw.height / raw.width)
    if target_w > dw:
        lines = flattest_lines(back, ox + dw // 10, ox + dw * 9 // 10, horizontal=True)
        back = stretch(back, lines, target_w - dw, horizontal=True)
        corners = stretch(corners, [x - ox for x in lines], target_w - dw, horizontal=True)
        dw = target_w
    elif target_h > dh:
        lines = flattest_lines(back, oy + dh // 10, oy + dh * 9 // 10, horizontal=False)
        back = stretch(back, lines, target_h - dh, horizontal=False)
        corners = stretch(corners, [y - oy for y in lines], target_h - dh, horizontal=False)
        dh = target_h
    shot = ImageOps.fit(raw, (dw, dh), Image.LANCZOS)
    screen = Image.new("RGBA", back.size, (0, 0, 0, 0))
    screen.paste(shot, (ox, oy))
    # The mask is opaque outside the rounded screen corners, in the bezel's colour
    screen.alpha_composite(corners, (ox, oy))
    # The frame image has a transparent screen hole; draw it over the screen
    return Image.alpha_composite(screen, back)


def compose(device, shot_path, bg_path, title, out, width, height, bg_y=1.0):
    canvas = ImageOps.fit(Image.open(bg_path).convert("RGB"), (width, height), Image.LANCZOS, centering=(0.5, bg_y))
    canvas = canvas.convert("RGBA")
    short = min(width, height)
    if title:
        size = round(short * 0.075)
        font = ImageFont.truetype(FONT, size)
        # A fixed baseline from the font size, not the glyphs, so accents and descenders never move the layout
        baseline = round(height * 0.055) + round(size * 0.75)
        ImageDraw.Draw(canvas).text((width / 2, baseline), title, font=font, fill="white", anchor="ms")
        area_top = baseline + round(size * 0.25) + round(short * 0.05)
    else:
        area_top = round(height * 0.12)
    area_bottom = height - round(short * 0.05)
    area_w = width * 0.9
    device_img = framed_device(device, shot_path)
    scale = min(area_w / device_img.width, (area_bottom - area_top) / device_img.height)
    device_img = device_img.resize((round(device_img.width * scale), round(device_img.height * scale)), Image.LANCZOS)
    x = (width - device_img.width) // 2
    y = area_top + ((area_bottom - area_top) - device_img.height) // 2
    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    shadow_alpha = device_img.getchannel("A").point(lambda a: a * 0.45)
    shadow.paste((0, 0, 0, 255), (x, y + round(short * 0.012)), shadow_alpha)
    canvas = Image.alpha_composite(canvas, shadow.filter(ImageFilter.GaussianBlur(short * 0.02)))
    canvas.alpha_composite(device_img, (x, y))
    canvas.convert("RGB").save(out, optimize=True)


def render_all(raw, out):
    for folder in ["tablet", "foldable_1x1", "foldable_4x3", "foldable_10x16"]:
        (out / folder).mkdir(parents=True, exist_ok=True)
    for lang, titles in TITLES.items():
        for scene, title in enumerate(titles, start=1):
            name = f"store_screenshot_{scene}_{lang}.png"
            compose("pixel_tablet:dark", raw / f"android_tablet/Android_tablet_{name}", WIDE_BG, title,
                    out / f"tablet/Android_tablet_{name}", 2560, 1440)
            compose("pixel_10_pro_fold/default", raw / f"android_foldable/Android_foldable_1x1_{name}", TALL_BG, title,
                    out / f"foldable_1x1/Android_foldable_1x1_{name}", 2160, 2160)
            # A higher background crop keeps the 4:3 titles on blue sky instead of the clouds
            compose("pixel_fold/default", raw / f"android_foldable/Android_foldable_4x3_{name}", TALL_BG, title,
                    out / f"foldable_4x3/Android_foldable_4x3_{name}", 2880, 2160, bg_y=0.45)
            print(f"scene {scene} {lang}")
        # Cover screen: the first scene only, without a title, like the iPhone Duo closed screenshot
        name = f"store_screenshot_1_{lang}.png"
        compose("pixel_fold/closed", raw / f"android_foldable/Android_foldable_10x16_{name}", TALL_BG, "",
                out / f"foldable_10x16/Android_foldable_10x16_{name}", 1350, 2160)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    render_all(Path(sys.argv[1]), Path(sys.argv[2]))
