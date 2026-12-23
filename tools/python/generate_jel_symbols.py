"""Generates the jel trail sign SVGs that have no hand-drawn `symbol_*.svg` yet, and widens the hand-drawn ones.

Every sign is a 120 × 100 (6:5) white box with a 5 px black frame, like the tt layer's signs. Symbols are drawn on a
100 × 100 square centred in it, bars and diagonal stripes stretch to the full width.
The set covers the `jel` values on two or more OSM route relations in Hungary, the ones around Dobogókő and the themed
routes of the trail symbol guide.

Usage: python3 tools/python/generate_jel_symbols.py [--force]
"""

import argparse
import math
import re
from pathlib import Path

SYMBOLS_DIR = Path(__file__).resolve().parents[2] / "shared/src/commonMain/moko-resources/images/symbols"

BLUE = "#0000cc"
RED = "#E60100"
GREEN = "#2A932C"
YELLOW = "#F3D900"
PURPLE = "#611a6a"
BLACK = "#000000"
ORANGE = "#F28C00"
SUN_ORANGE = "#FF9A3C"
WHITE = "#ffffff"
SHELL_BLUE = "#1F4E9C"

VIEW_WIDTH = 120
SQUARE = 100
# Hand-drawn signs whose bar or stripe runs from frame to frame
FULL_WIDTH = {"k", "p", "s", "z", "katl", "patl", "satl", "zatl"}
# Not jel signs, they stay square
NOT_JEL = {"stripe_colors"}
SQUARE_VIEW_BOX = 'viewBox="0 0 100 100"'
FRAME = re.compile(r'\s*<path d="[^"]*" fill="([^"]+)" stroke="#000000" stroke-width="5" />')

COLOURS = {"k": BLUE, "p": RED, "z": GREEN, "s": YELLOW, "l": PURPLE, "f": BLACK}


def circle(cx: float, cy: float, r: float) -> str:
    return f"M{cx - r:g},{cy}a{r:g},{r:g} 0 1,0 {2 * r:g},0a{r:g},{r:g} 0 1,0 {-2 * r:g},0z"


def fill(d: str, colour: str) -> str:
    return f'  <path d="{d}" fill="{colour}" />'


def stroke(d: str, colour: str, width: float, join: str = "round") -> str:
    return (
        f'  <path d="{d}" fill="none" stroke="{colour}" stroke-width="{width:g}" '
        f'stroke-linecap="round" stroke-linejoin="{join}" />'
    )


def svg(shapes: list[str], background: str = WHITE, content: str = "square") -> str:
    """
    `content`: `square` centres 100 × 100 shapes, `stretch` scales them to the full width, `wide` draws them as is.
    """
    width = 24 * VIEW_WIDTH / SQUARE
    frame = (
        f'  <path d="M0.565,0.583h{VIEW_WIDTH - 1.008:g}v98.992h-{VIEW_WIDTH - 1.008:g}z" '
        f'fill="{background}" stroke="#000000" stroke-width="5" />'
    )
    transform = {
        "square": f"translate({(VIEW_WIDTH - SQUARE) / 2:g},0)",
        "stretch": f"scale({VIEW_WIDTH / SQUARE:g},1)",
        "wide": None,
    }[content]
    body = "\n".join(shapes)
    if transform:
        body = f'  <g transform="{transform}">\n{body}\n  </g>'
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width:g}" height="24" viewBox="0 0 {VIEW_WIDTH} 100">\n'
        f"{frame}\n{body}\n</svg>\n"
    )


def widen(text: str, full_width: bool) -> str | None:
    """
    A hand-drawn 100 × 100 sign in the 120 × 100 frame, `None` when it is not one.
    """
    match = FRAME.search(text)
    if SQUARE_VIEW_BOX not in text or match is None:
        return None
    shapes = text[match.end():text.rindex("</svg>")].strip("\n").splitlines()
    return svg(shapes, background=match[1], content="stretch" if full_width else "square")


def bicycle(colour: str) -> list[str]:
    return [
        fill(circle(27, 70, 15), colour),
        fill(circle(73, 70, 15), colour),
        stroke("M27,70L43,46L65,46L73,70M43,46L51,70L65,46M41,40L49,40", colour, 7),
        fill(circle(62, 17, 8), colour),
        stroke("M59,28L49,42M57,32L68,40", colour, 7),
    ]


def slash(colour: str) -> list[str]:
    return [fill("M3,85L85,3L97,15L15,97z", colour)]


def backslash(colour: str) -> list[str]:
    return [fill("M15,3L97,85L85,97L3,15z", colour)]


def horse(colour: str) -> list[str]:
    return [
        fill(
            "M24,86L28,62C30,44 40,28 52,20L54,10L62,18C74,22 84,34 88,48L90,58L80,62L68,52"
            "L60,58C66,66 72,76 74,86z",
            colour,
        )
    ]


def turned_t(colour: str) -> list[str]:
    return [
        fill(
            "M60,15C53.373,15 48,20.373 48,27C48,30.552 49.547,33.74 52,35.938L52,70L30,70L30,85"
            "L90,85L90,70L68,70L68,35.938C70.453,33.74 72,30.552 72,27C72,20.373 66.627,15 60,15z",
            colour,
        )
    ]


def leaf(colour: str) -> list[str]:
    return [
        fill("M18,84C16,48 42,18 84,16C84,56 58,84 18,84z", colour),
        stroke("M24,78L68,32", WHITE, 4),
    ]


def shell() -> list[str]:
    rays = []
    for angle in range(-70, 71, 14):
        rad = math.radians(angle)
        rays.append(f"M26,50L{26 + 42 * math.cos(rad):.1f},{50 + 42 * math.sin(rad):.1f}")
    return [stroke("".join(rays), YELLOW, 5), fill(circle(26, 50, 12), YELLOW)]


def crossed_hammers(colour: str) -> list[str]:
    return [
        stroke("M24,84L66,34M76,84L34,34", colour, 9),
        stroke("M54,22L80,48M20,48L46,22", colour, 14, join="miter"),
    ]


def alp_swoosh() -> list[str]:
    return [stroke("M72,22C42,12 22,34 46,48C68,60 62,84 28,80", WHITE, 13)]


def letter_z(colour: str) -> list[str]:
    return [stroke("M22,20L78,20L22,80L78,80", colour, 14, join="miter")]


def letter_r(colour: str) -> list[str]:
    return [stroke("M30,85L30,16L54,16C76,16 76,52 54,52L30,52M50,52L72,85", colour, 13, join="miter")]


def letter_p(colour: str) -> list[str]:
    return [stroke("M32,86L32,16L58,16C82,16 82,56 58,56L32,56", colour, 14, join="miter")]


def runner(colour: str) -> list[str]:
    return [
        fill(circle(62, 17, 9), colour),
        stroke("M58,31L45,56M39,38L56,33L68,46M45,56L61,68L56,86M45,56L34,72L18,73", colour, 9),
    ]


def pearl_ring(colour: str) -> list[str]:
    return [fill(circle(50 + 30 * math.cos(math.radians(a)), 50 + 30 * math.sin(math.radians(a)), 7), colour)
            for a in range(0, 360, 36)]


def flower(colour: str) -> list[str]:
    petals = [
        fill(circle(50 + 15 * math.cos(math.radians(a)), 50 + 15 * math.sin(math.radians(a)), 10), colour)
        for a in range(-90, 270, 72)
    ]
    return [stroke(circle(50, 50, 36), colour, 6), *petals, fill(circle(50, 50, 6), WHITE)]


def letter_t(colour: str) -> list[str]:
    return [fill("M40,15h20v70h-20z", colour), fill("M15,14.208h70v20h-70z", colour)]


def letter_l(colour: str) -> list[str]:
    return [fill("M15,15h25v70h-25z", colour), fill("M15,60h70v25h-70z", colour)]


def bar(colour: str) -> list[str]:
    return [fill("M3,33h94v34h-94z", colour)]


def chapel(colour: str) -> list[str]:
    return [
        fill("M85,85 L15,84.906 50.197,60 85,85z", colour),
        fill("M40,15h20v55h-20z", colour),
        fill("M25,30h50v18.275h-50z", colour),
    ]


def ivv_disc(colour: str) -> list[str]:
    return [fill(circle(50, 50, 38), colour), stroke(circle(50, 50, 24), WHITE, 6), fill(circle(50, 50, 9), WHITE)]


def heart(colour: str) -> list[str]:
    return [
        fill(
            "M50,88L17,54C4,40 12,14 33,15C42,16 48,22 50,30C52,22 58,16 67,15C88,14 96,40 83,54z",
            colour,
        )
    ]


def trapezoid(colour: str) -> list[str]:
    return [fill("M12,78L30,22L70,22L88,78z", colour)]


def sunrise(colour: str) -> list[str]:
    return [
        fill("M22,54A28,28 0 0,1 78,54z", colour),
        stroke("M25,64A26,26 0 0,0 75,64", colour, 7),
    ]


def crescent_bastion(colour: str) -> list[str]:
    return [
        fill("M36,16A16,16 0 1,0 64,16A14.3,14.3 0 1,1 36,16z", colour),
        fill("M18,48h14v10h8v-10h20v10h8v-10h14v22h-8v18h-48v-18h-8z", colour),
    ]


def mountain_m(colour: str) -> list[str]:
    return [fill("M8,80L34,20L50,54L66,20L92,80L78,80L66,52L56,74L44,74L34,52L22,80z", colour)]


def letters_stm(colour: str) -> list[str]:
    return [
        stroke("M40,36C36,26 16,26 16,39C16,52 40,48 40,63C40,80 16,80 12,70", colour, 8),
        stroke("M44,28h20M54,28v24", colour, 6, join="miter"),
        stroke("M70,82V28L87,62L104,28V82", colour, 8, join="miter"),
    ]


def nordic_walker(colour: str) -> list[str]:
    return [
        fill(circle(60, 16, 8), colour),
        stroke("M56,28L46,56L58,70L56,86M46,56L36,72L24,80M54,34L68,46M52,36L38,48", colour, 8),
        stroke("M68,42L76,88M38,44L18,88", colour, 4),
    ]


def grapes(colour: str) -> list[str]:
    berries = [(32, 38), (50, 38), (68, 38), (41, 54), (59, 54), (50, 70)]
    return [
        stroke("M50,30C52,20 60,15 72,12", colour, 5),
        *[fill(circle(x, y, 8.5), colour) for x, y in berries],
    ]


def wine_glass(colour: str) -> list[str]:
    return [
        fill("M28,14h44C72,44 62,56 50,56C38,56 28,44 28,14z", colour),
        fill("M47,55h6v22h-6z", colour),
        fill("M32,76h36v8h-36z", colour),
    ]


def two_bars(top: str, bottom: str) -> list[str]:
    return [fill("M3,20h94v30h-94z", top), fill("M3,50h94v30h-94z", bottom)]


def circled_r(colour: str) -> list[str]:
    return [
        stroke("M71.9,24A34,34 0 1,0 71.9,76", colour, 12, join="miter"),
        stroke("M38,36V64M46,64V36H54C62,36 62,50 54,50H46M54,50L62,64", colour, 6, join="miter"),
    ]


def crown_bar(colour: str) -> list[str]:
    return [
        fill("M18,56V28L32,42L42,22L50,36L58,22L68,42L82,28V56z", colour),
        fill("M18,64h64v10h-64z", colour),
    ]


def letter_m(colour: str) -> list[str]:
    return [fill("M20,82V20h14l16,24l16,-24h14v62h-13v-41l-17,24l-17,-24v41z", colour)]


def fruit_leaf(colour: str) -> list[str]:
    return [
        stroke("M50,32C50,24 52,18 56,13", colour, 4),
        fill("M55,22C59,11 70,9 78,13C72,22 62,25 55,22z", colour),
    ]


def apple(colour: str) -> list[str]:
    return [
        fill("M50,32C38,22 16,26 16,52C16,74 34,90 50,84C66,90 84,74 84,52C84,26 62,22 50,32z", colour),
        *fruit_leaf(colour),
    ]


def apricot(colour: str) -> list[str]:
    return [
        fill("M50,28C26,28 16,46 18,60C20,78 36,88 50,88C64,88 80,78 82,60C84,46 74,28 50,28z", colour),
        stroke("M50,32C43,50 43,68 50,84", WHITE, 3),
        *fruit_leaf(colour),
    ]


def four_dots(colour: str) -> list[str]:
    return [fill(circle(x, y, 12), colour) for x, y in ((37, 37), (63, 37), (37, 63), (63, 63))]


def two_rings(colour: str) -> list[str]:
    return [stroke(circle(37, 50, 19), colour, 6), stroke(circle(63, 50, 19), colour, 6)]


def ring(colour: str) -> list[str]:
    return [stroke(circle(50, 50, 28), colour, 10)]


def blowpipe(colour: str) -> list[str]:
    return [
        stroke("M34,36H66M50,36V74", colour, 8),
        stroke(circle(24, 36, 9) + circle(76, 36, 9), colour, 7),
        fill(circle(50, 78, 10), colour),
    ]


def waves(colour: str) -> list[str]:
    return [stroke("M14,50C30,30 46,38 56,40C70,42 80,34 88,28M12,70C28,52 44,58 56,60C70,62 82,54 88,48", colour, 8)]


def tree_ring(colour: str, ring_colour: str) -> list[str]:
    return [
        stroke(circle(50, 52, 32), ring_colour, 8),
        fill("M50,18C62,34 68,46 68,58C68,70 60,76 50,76C40,76 32,70 32,58C32,46 38,34 50,18z", colour),
        stroke("M50,40V78", WHITE, 4),
    ]


def crocodile(colour: str) -> list[str]:
    return [
        fill("M84,26H44C26,26 14,38 14,52C14,66 26,78 44,78H84V64H46C38,64 32,58 32,52C32,46 38,40 46,40H84z", colour),
        fill("M50,40l4,8l4,-8zM62,40l4,8l4,-8zM50,64l4,-8l4,8zM62,64l4,-8l4,8z", colour),
        fill(circle(40, 33, 4), WHITE),
    ]


def castle(colour: str) -> list[str]:
    return [fill("M22,86V34h12v10h8v-10h16v10h8v-10h12v52h-20v-20a6,6 0 0,0 -16,0v20z", colour)]


def symbols() -> dict[str, str]:
    result = {}
    for letter in "kpzs":
        colour = COLOURS[letter]
        result[f"{letter}mtb"] = svg(bicycle(colour))
        result[f"{letter}fut"] = svg(runner(colour))
        result[f"{letter}lo"] = svg(horse(colour))
        result[f"{letter}atl"] = svg(slash(colour), content="stretch")
    for letter in "kz":
        result[f"{letter}atlv"] = svg(backslash(COLOURS[letter]), content="stretch")
        result[f"{letter}ivv"] = svg(ivv_disc(COLOURS[letter]))
        result[f"{letter}tfl"] = svg(leaf(COLOURS[letter]))
    for letter in "kpz":
        result[f"{letter}sziv"] = svg(heart(COLOURS[letter]))
    result["flo"] = svg(horse(BLACK))
    result["zbic"] = svg(bicycle(YELLOW), background=GREEN)
    result["zut"] = svg(letter_z(GREEN))
    result["ppec"] = svg(turned_t(RED), content="wide")
    result["stj"] = svg(shell(), background=SHELL_BLUE)
    result["but"] = svg(crossed_hammers(BLACK))
    result["salp"] = svg(alp_swoosh(), background=YELLOW)
    result["palp"] = svg(alp_swoosh(), background=RED)
    result["refut"] = svg(letter_r(BLUE))
    result["fput"] = svg(letter_p(BLACK))
    result["zput"] = svg(letter_p(GREEN))
    result["sgy"] = svg(pearl_ring(YELLOW))
    result["ste"] = svg(flower(RED))
    result["ft"] = svg(letter_t(BLACK))
    result["lt"] = svg(letter_t(PURPLE))
    result["ll"] = svg(letter_l(PURPLE))
    result["ls"] = svg(bar(PURPLE), content="stretch")
    result["ltmp"] = svg(chapel(PURPLE))
    result["vcv"] = svg(trapezoid(ORANGE))
    result["shor"] = svg(sunrise(SUN_ORANGE))
    result["tny"] = svg(crescent_bastion(BLACK))
    result["mberc"] = svg(mountain_m(BLUE))
    result["pstm"] = svg(letters_stm(RED), content="wide")
    result["pek"] = svg(two_bars(BLUE, YELLOW), content="stretch")
    result["nw"] = svg(nordic_walker(BLACK))
    result["pnw"] = svg(nordic_walker(RED))
    result["znw"] = svg(nordic_walker(GREEN))
    result["zszolo"] = svg(grapes(GREEN))
    result["sszolo"] = svg(grapes(YELLOW))
    result["pbor"] = svg(wine_glass(RED))
    result["stm"] = svg(letters_stm(YELLOW), content="wide")
    result["pszolo"] = svg(grapes(RED))
    result["rc"] = svg(circled_r(GREEN))
    result["bfk"] = svg(crown_bar(BLUE))
    result["pmet"] = svg(letter_m(RED))
    result["sbarack"] = svg(apricot(YELLOW))
    result["palma"] = svg(apple(RED))
    result["hput"] = svg(two_rings(YELLOW))
    result["pkor"] = svg(ring(RED))
    result["zuveg"] = svg(blowpipe(GREEN))
    result["ldu"] = svg(waves(PURPLE))
    result["prst"] = svg(tree_ring(GREEN, BLUE))
    result["zkroki"] = svg(crocodile(GREEN))
    result["pvv"] = svg(castle(RED))
    for letter in "kpzs":
        result[f"{letter}lhr"] = svg(four_dots(COLOURS[letter]))
    for letter in "psf":
        result[f"{letter}tfl"] = svg(leaf(COLOURS[letter]))
    return result


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--force", action="store_true", help="overwrite existing files")
    args = parser.parse_args()

    for value, content in symbols().items():
        path = SYMBOLS_DIR / f"symbol_{value}.svg"
        if path.exists() and not args.force:
            print(f"skip   {path.name} (exists)")
            continue
        path.write_text(content)
        print(f"write  {path.name}")

    generated = {f"symbol_{value}.svg" for value in symbols()}
    for path in sorted(SYMBOLS_DIR.glob("symbol_*.svg")):
        value = path.stem.removeprefix("symbol_")
        if path.name in generated or value in NOT_JEL:
            continue
        widened = widen(path.read_text(), value in FULL_WIDTH)
        if widened is not None:
            path.write_text(widened)
            print(f"widen  {path.name}")


if __name__ == "__main__":
    main()
