"""Draws Eldoria's textures.

Run from the repository root:
    python3 tools/gen_textures.py <vanilla assets/minecraft/textures>

Blocks, plants and most items are drawn from scratch (noise, palettes and shapes). Mob skins, armor layers, Mithril
tool icons and spawn eggs are recolored from the vanilla textures, so they fit the vanilla models they use.
"""
import colorsys
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent / "src" / "main" / "resources" / "assets"
OUT = ROOT / "eldoria" / "textures"
VANILLA = Path(sys.argv[1]) if len(sys.argv) > 1 else None


def hexrgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def ramp(*colors):
    return np.array([hexrgb(c) for c in colors], dtype=np.float64)


def save(img, *path):
    p = OUT.joinpath(*path)
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


# ---------------------------------------------------------------- noise and palettes

def value_noise(size, cells, rng):
    """Tileable smooth noise in [0, 1]."""
    grid = rng.random((cells, cells))
    out = np.zeros((size, size))
    for y in range(size):
        for x in range(size):
            fx, fy = x * cells / size, y * cells / size
            x0, y0 = int(fx) % cells, int(fy) % cells
            x1, y1 = (x0 + 1) % cells, (y0 + 1) % cells
            tx, ty = fx - int(fx), fy - int(fy)
            tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
            a = grid[y0, x0] * (1 - tx) + grid[y0, x1] * tx
            b = grid[y1, x0] * (1 - tx) + grid[y1, x1] * tx
            out[y, x] = a * (1 - ty) + b * ty
    return out


def fractal(size, rng, octaves=((2, 0.5), (4, 0.3), (8, 0.2))):
    n = sum(value_noise(size, c, rng) * w for c, w in octaves)
    return (n - n.min()) / (n.max() - n.min() + 1e-9)


def paint(values, palette):
    """Maps values in [0, 1] onto a palette (darkest first)."""
    idx = np.clip((values * len(palette)).astype(int), 0, len(palette) - 1)
    return palette[idx]


def to_img(rgb, alpha=None):
    rgb = np.clip(rgb, 0, 255).astype(np.uint8)
    if alpha is None:
        return Image.fromarray(rgb, "RGB").convert("RGBA")
    a = np.clip(alpha, 0, 255).astype(np.uint8)
    return Image.fromarray(np.dstack([rgb, a]), "RGBA")


def textured(palette, seed, size=16, speckle=0.0, octaves=((2, 0.5), (4, 0.3), (8, 0.2))):
    rng = np.random.default_rng(seed)
    v = fractal(size, rng, octaves)
    if speckle:
        v = np.clip(v + (rng.random((size, size)) - 0.5) * speckle, 0, 0.999)
    return paint(v, palette)


def bevel(rgb, light=1.18, dark=0.78):
    out = rgb.copy()
    out[0, :] *= light
    out[:, 0] *= light
    out[-1, :] *= dark
    out[:, -1] *= dark
    return out


def recolor(img, hue=None, sat=None, val=1.0, ramp_colors=None, hue_shift=None):
    """Recolors an RGBA image: set or shift hue and saturation, or map brightness onto a color ramp."""
    a = np.array(img.convert("RGBA")).astype(np.float64)
    out = a.copy()
    for y in range(a.shape[0]):
        for x in range(a.shape[1]):
            r, g, b, al = a[y, x]
            if al == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if ramp_colors is not None:
                c = ramp_colors[min(len(ramp_colors) - 1, int(v * len(ramp_colors)))]
                out[y, x, :3] = c
                continue
            if hue_shift is not None:
                h = (h + hue_shift) % 1.0
            if hue is not None:
                h = hue
            if sat is not None:
                s = min(1.0, sat if s > 0.05 or hue is not None else s)
            r2, g2, b2 = colorsys.hsv_to_rgb(h, s, min(1.0, v * val))
            out[y, x, :3] = (r2 * 255, g2 * 255, b2 * 255)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")


def vanilla(*path):
    return Image.open(VANILLA.joinpath(*path)).convert("RGBA")


# ---------------------------------------------------------------- palettes

DUSK = ramp("#241d33", "#2f2642", "#3a2f52", "#463962", "#534472", "#615182")
ABYSS = ramp("#0b0d16", "#121624", "#191e31", "#20273f", "#2a334f")
SOIL = ramp("#2a1c22", "#38252c", "#463038", "#553b44", "#644750")
TEAL = ramp("#0f4a4a", "#146160", "#1b7a76", "#239490", "#2fb0a8", "#45cfc3")
MOSS = ramp("#3d1240", "#561a5a", "#702375", "#8b2e91", "#a63dac")
AMBER = ramp("#a2581b", "#bf6f22", "#d6882b", "#e8a23a", "#f4bd55")
PEARL = ramp("#c9b8c9", "#d8c9d6", "#e5d9e2", "#efe6ec", "#f8f2f6")
ASH = ramp("#2c2a2a", "#3a3737", "#494545", "#585353", "#686262")
EMBER = ramp("#1f0c0a", "#2e110d", "#3d1611", "#4c1b14")
RIME = ramp("#7f9fb8", "#94b4cb", "#a9c8dc", "#bfdaeb", "#d6ecf8")
MITHRIL = ramp("#24324a", "#3b5778", "#5a80a8", "#7fa8cf", "#a9cdee", "#d7eeff")
WOODS = {
    "silverwood": dict(bark=ramp("#8c9198", "#a4a9b0", "#bcc1c7", "#d3d7dc"), inner=ramp("#d9dbe0", "#e6e8ec", "#f2f3f6"),
                       planks=ramp("#9aa3ae", "#aeb7c1", "#c2cad3", "#d6dde4"), leaves=ramp("#1f6f78", "#2a8f98", "#3bb2b8", "#62d6d2", "#a8f0e8"),
                       sparkle="#e8fffb"),
    "duskwood": dict(bark=ramp("#1e1426", "#2b1c37", "#392548", "#47305a"), inner=ramp("#5b3a6e", "#6d4882", "#805796"),
                     planks=ramp("#3a2350", "#4a2e64", "#5b3a78", "#6c478c"), leaves=ramp("#5a1658", "#7a1f74", "#9c2b8f", "#c040a8", "#e36bc6"),
                     sparkle="#ffd1f4"),
    "sunwood": dict(bark=ramp("#6b3a14", "#81481a", "#975720", "#ad6727"), inner=ramp("#d8a446", "#e6b856", "#f2cc69"),
                    planks=ramp("#b8772a", "#cb8a34", "#dc9e40", "#ebb24f"), leaves=ramp("#a8480f", "#c86214", "#e07e1c", "#f2a12c", "#ffc94a"),
                    sparkle="#fff1a8"),
}


# ---------------------------------------------------------------- blocks

def stone_like(name, palette, seed, cracks=0, crack_color=None, glow=None):
    rng = np.random.default_rng(seed)
    rgb = textured(palette, seed, speckle=0.25)
    if cracks:
        for _ in range(cracks):
            x, y = rng.integers(0, 16, 2)
            for _ in range(rng.integers(3, 7)):
                rgb[y % 16, x % 16] = hexrgb(crack_color) if crack_color else palette[0] * 0.8
                x += rng.integers(-1, 2)
                y += rng.integers(0, 2)
    if glow:
        for _ in range(glow[1]):
            x, y = rng.integers(0, 16, 2)
            rgb[y, x] = hexrgb(glow[0])
    save(to_img(rgb), "block", name + ".png")
    return rgb


def bricks(name, palette, seed, mortar):
    rgb = textured(palette, seed, speckle=0.2)
    for y in range(16):
        for x in range(16):
            row = y // 4
            offset = 4 if row % 2 else 0
            if y % 4 == 3 or (x + offset) % 8 == 7:
                rgb[y, x] = hexrgb(mortar)
            elif y % 4 == 0:
                rgb[y, x] = rgb[y, x] * 1.12
    save(to_img(rgb), "block", name + ".png")


def polished(name, palette, seed):
    rgb = textured(palette[1:-1], seed, octaves=((2, 0.7), (4, 0.3)))
    rgb = bevel(rgb, 1.25, 0.7)
    rgb[1, 1:-1] *= 1.1
    save(to_img(rgb), "block", name + ".png")


def chiseled(name, palette, seed, rune):
    rgb = textured(palette[1:-1], seed, octaves=((2, 0.7), (4, 0.3)))
    rgb = bevel(rgb, 1.25, 0.7)
    rgb[2:14, 2] = rgb[2:14, 13] = rgb[2, 2:14] = rgb[13, 2:14] = palette[0]
    c = hexrgb(rune)
    for x, y in [(7, 4), (8, 4), (6, 5), (9, 5), (5, 6), (10, 6), (7, 6), (8, 6), (7, 7), (8, 7), (7, 8), (8, 8),
                 (5, 9), (10, 9), (6, 10), (9, 10), (7, 11), (8, 11), (4, 7), (11, 7), (4, 8), (11, 8)]:
        rgb[y, x] = c
    save(to_img(rgb), "block", name + ".png")


def ore(name, base_rgb, gem_palette, seed, shape="chunks"):
    rng = np.random.default_rng(seed)
    rgb = base_rgb.copy()
    clusters = [(3, 4), (10, 3), (6, 10), (12, 11), (2, 12)]
    for cx, cy in clusters:
        pts = [(0, 0), (1, 0), (0, 1), (1, 1), (-1, 0), (0, -1)] if shape == "chunks" else [(0, 0), (1, -1), (-1, 1), (0, 1), (1, 0)]
        for i, (dx, dy) in enumerate(pts):
            if rng.random() < 0.85:
                x, y = (cx + dx) % 16, (cy + dy) % 16
                rgb[y, x] = gem_palette[min(len(gem_palette) - 1, (i + rng.integers(0, 2)) % len(gem_palette))]
        rgb[cy, cx] = gem_palette[-1]
    save(to_img(rgb), "block", name + ".png")


def crystal(name, palette, seed, alpha=210):
    rng = np.random.default_rng(seed)
    rgb = np.zeros((16, 16, 3))
    a = np.full((16, 16), alpha, dtype=np.float64)
    # Facets: diagonal bands of different brightness.
    for y in range(16):
        for x in range(16):
            band = ((x + y) // 4 + (x - y + 16) // 6) % len(palette)
            rgb[y, x] = palette[band]
    for _ in range(10):
        x, y = rng.integers(0, 16, 2)
        rgb[y, x] = palette[-1] * 1.1
    rgb = bevel(rgb, 1.2, 0.8)
    a[0, :] = a[:, 0] = a[-1, :] = a[:, -1] = 255
    save(to_img(rgb, a), "block", name + ".png")


def grass(name, top_palette, soil_rgb, seed, glow):
    rng = np.random.default_rng(seed)
    top = textured(top_palette[:-1], seed, speckle=0.15, octaves=((2, 0.4), (4, 0.4), (8, 0.2)))
    for _ in range(3):
        x, y = rng.integers(0, 16, 2)
        top[y, x] = hexrgb(glow)
    save(to_img(top), "block", name + "_top.png")
    side = soil_rgb.copy()
    for x in range(16):
        depth = 3 + int(rng.integers(0, 3))
        for y in range(depth):
            side[y, x] = top_palette[min(len(top_palette) - 1, 4 - y + int(rng.integers(0, 2)))]
        if rng.random() < 0.25:
            side[depth, x] = top_palette[1]
    side[0, rng.integers(0, 16)] = hexrgb(glow)
    save(to_img(side), "block", name + "_side.png")


def log(wood, seed):
    p = WOODS[wood]
    rng = np.random.default_rng(seed)
    side = np.zeros((16, 16, 3))
    stripes = rng.random(16)
    for x in range(16):
        for y in range(16):
            v = stripes[x] * 0.7 + rng.random() * 0.3
            side[y, x] = p["bark"][min(3, int(v * 4))]
    for _ in range(4):
        x, y = rng.integers(0, 16), rng.integers(0, 14)
        side[y:y + 2, x] = p["bark"][0]
    save(to_img(side), "block", f"{wood}_log.png")
    top = np.zeros((16, 16, 3))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 6.6:
                top[y, x] = p["bark"][1 + (x + y) % 2]
            else:
                top[y, x] = p["inner"][int(d) % 3]
    save(to_img(top), "block", f"{wood}_log_top.png")


def planks(wood, seed):
    p = WOODS[wood]
    rng = np.random.default_rng(seed)
    rgb = np.zeros((16, 16, 3))
    for y in range(16):
        board = y // 4
        for x in range(16):
            grain = (math.sin(x * 0.9 + board * 2.1) + 1) / 2 * 0.5 + rng.random() * 0.25 + 0.15
            rgb[y, x] = p["planks"][min(3, int(grain * 4))]
        if y % 4 == 3:
            rgb[y, :] = p["planks"][0] * 0.85
    for board in range(4):
        x = (board * 7 + 3) % 16
        rgb[board * 4:board * 4 + 3, x] = p["planks"][0]
    save(to_img(rgb), "block", f"{wood}_planks.png")


def leaves(wood, seed):
    p = WOODS[wood]
    rng = np.random.default_rng(seed)
    v = fractal(16, rng, ((4, 0.5), (8, 0.5)))
    rgb = paint(v, p["leaves"])
    a = np.where(rng.random((16, 16)) < 0.16, 0, 255).astype(np.float64)
    for _ in range(5):
        x, y = rng.integers(0, 16, 2)
        rgb[y, x] = hexrgb(p["sparkle"])
        a[y, x] = 255
    save(to_img(rgb, a), "block", f"{wood}_leaves.png")


def sprite(name, pixels, folder="block"):
    """Draws a 16x16 sprite from a list of (x, y, color) and lines."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x, y, c in pixels:
        if 0 <= x < 16 and 0 <= y < 16:
            img.putpixel((x, y), hexrgb(c) + (255,))
    save(img, folder, name + ".png")
    return img


def stem_lines(color_dark, color, base_x=7, top=8, wobble=0):
    px = []
    for y in range(top, 16):
        x = base_x + (wobble if y < 12 else 0)
        px += [(x, y, color), (x + 1, y, color_dark)]
    return px


def flower(name, petal, center, stem="#2f8f6a", stem_dark="#1f6a4c", shape="star"):
    px = stem_lines(stem_dark, stem, top=8)
    px += [(5, 12, stem), (6, 11, stem), (10, 11, stem), (9, 12, stem_dark)]
    if shape == "star":
        for x, y in [(7, 2), (8, 2), (7, 3), (8, 3), (4, 5), (5, 5), (10, 5), (11, 5), (5, 6), (10, 6), (6, 7), (9, 7), (5, 8), (10, 8),
                     (6, 4), (9, 4), (7, 8), (8, 8), (6, 5), (9, 5), (6, 6), (9, 6)]:
            px.append((x, y, petal))
        for x, y in [(7, 5), (8, 5), (7, 6), (8, 6), (7, 4), (8, 4)]:
            px.append((x, y, center))
    elif shape == "crescent":
        for x, y in [(6, 2), (7, 2), (8, 2), (5, 3), (9, 3), (4, 4), (10, 4), (4, 5), (10, 5), (5, 6), (9, 6), (6, 7), (7, 7), (8, 7),
                     (5, 4), (9, 4), (5, 5), (9, 5), (6, 3), (8, 3)]:
            px.append((x, y, petal))
        for x, y in [(7, 4), (7, 5), (6, 5), (8, 5), (7, 3)]:
            px.append((x, y, center))
    elif shape == "lily":
        for x, y in [(7, 1), (8, 1), (6, 2), (9, 2), (5, 3), (10, 3), (4, 4), (11, 4), (5, 5), (10, 5), (6, 6), (9, 6), (6, 3), (9, 3),
                     (5, 4), (10, 4), (6, 4), (9, 4), (6, 5), (9, 5), (7, 6), (8, 6)]:
            px.append((x, y, petal))
        for x, y in [(7, 2), (8, 2), (7, 3), (8, 3), (7, 4), (8, 4), (7, 5), (8, 5)]:
            px.append((x, y, center))
    elif shape == "bell":
        for x, y in [(6, 3), (7, 3), (8, 3), (9, 3), (5, 4), (10, 4), (5, 5), (10, 5), (4, 6), (11, 6), (4, 7), (5, 7), (10, 7), (11, 7),
                     (6, 4), (9, 4), (6, 5), (9, 5), (5, 6), (10, 6), (7, 4), (8, 4)]:
            px.append((x, y, petal))
        for x, y in [(7, 5), (8, 5), (6, 6), (7, 6), (8, 6), (9, 6), (7, 7), (8, 7)]:
            px.append((x, y, center))
        px += [(7, 2, stem), (8, 2, stem)]
    sprite(name, px)


def mushroom_small(name, cap, spots, stem):
    px = []
    for y in range(10, 16):
        px += [(7, y, stem), (8, y, stem)]
    for y, (a, b) in enumerate([(6, 9), (4, 11), (3, 12), (3, 12), (3, 12)]):
        for x in range(a, b + 1):
            px.append((x, 5 + y, cap))
    px += [(5, 6, spots), (9, 7, spots), (6, 8, spots), (10, 9, spots), (4, 8, spots)]
    sprite(name, px)


def fern(name, color, dark, glow):
    rng = np.random.default_rng(7)
    px = []
    for base, lean in [(4, -1), (8, 0), (11, 1)]:
        for y in range(3, 16):
            x = base + int(lean * (15 - y) / 6)
            px.append((x, y, color if y % 2 else dark))
            if y % 3 == 0:
                px += [(x - 1, y, dark), (x + 1, y, color)]
    for _ in range(4):
        px.append((int(rng.integers(2, 14)), int(rng.integers(2, 8)), glow))
    sprite(name, px)


def sapling(wood):
    p = WOODS[wood]
    hexes = ["#%02x%02x%02x" % tuple(int(v) for v in c) for c in p["leaves"]]
    bark = "#%02x%02x%02x" % tuple(int(v) for v in p["bark"][1])
    px = [(7, y, bark) for y in range(9, 16)] + [(8, y, bark) for y in range(11, 16)]
    rng = np.random.default_rng(len(wood))
    for y in range(2, 11):
        w = 4 - abs(y - 6) // 2
        for x in range(7 - w, 9 + w):
            if rng.random() < 0.85:
                px.append((x, y, hexes[int(rng.integers(1, len(hexes)))]))
    sprite(f"{wood}_sapling", px)


def mushroom_blocks():
    rng = np.random.default_rng(3)
    stem = textured(ramp("#b9b0c8", "#c8c0d6", "#d6cfe2", "#e4def0"), 31, octaves=((1, 0.2), (8, 0.8)))
    for x in range(0, 16, 4):
        stem[:, x] = stem[:, x] * 0.88
    save(to_img(stem), "block", "glowcap_stem.png")
    for name, pal, spot in [("blue_glowcap", ramp("#123b8f", "#1a4fb5", "#2366d6", "#3a84f0"), "#9ff6ff"),
                            ("pink_glowcap", ramp("#8f1260", "#b51a7a", "#d62394", "#f03aae"), "#ffd0f6")]:
        rgb = textured(pal, len(name), octaves=((2, 0.6), (4, 0.4)))
        for cx, cy, r in [(3, 3, 1.6), (11, 4, 2.0), (6, 11, 1.8), (13, 12, 1.2), (8, 7, 1.0)]:
            for y in range(16):
                for x in range(16):
                    if math.hypot(x - cx, y - cy) <= r:
                        rgb[y, x] = hexrgb(spot)
        save(to_img(rgb), "block", name + ".png")


def arcane_core():
    rgb = textured(ABYSS, 99, octaves=((2, 0.6), (4, 0.4)))
    rgb = bevel(rgb, 1.3, 0.6)
    for i in range(16):
        d = abs(i - 7.5)
        if d < 6:
            rgb[i, 7] = rgb[i, 8] = hexrgb("#c77dff")
            rgb[7, i] = rgb[8, i] = hexrgb("#c77dff")
    for y in range(16):
        for x in range(16):
            if abs(math.hypot(x - 7.5, y - 7.5) - 5) < 0.6:
                rgb[y, x] = hexrgb("#7b2cbf")
    rgb[6:10, 6:10] = hexrgb("#f3d9ff")
    save(to_img(rgb), "block", "arcane_core.png")


def blocks():
    dusk = stone_like("duskstone", DUSK, 1, cracks=3)
    abyss = textured(ABYSS, 2, speckle=0.3, octaves=((1, 0.2), (2, 0.3), (8, 0.5)))
    for y in range(0, 16, 4):
        abyss[y, :] *= 0.85
    save(to_img(abyss), "block", "abyssal_slate.png")
    polished("polished_duskstone", DUSK, 3)
    bricks("duskstone_bricks", DUSK, 4, "#1c1628")
    bricks("abyssal_slate_bricks", ABYSS, 5, "#06070c")
    chiseled("chiseled_duskstone", DUSK, 6, "#7df9ff")
    soil = textured(SOIL, 7, speckle=0.3)
    save(to_img(soil), "block", "dusk_soil.png")
    grass("lumen_grass", TEAL, soil, 8, "#b8fff4")
    save(to_img(textured(MOSS, 9, speckle=0.3, octaves=((4, 0.5), (8, 0.5)))), "block", "twilight_moss.png")
    save(to_img(textured(AMBER, 10, speckle=0.5, octaves=((4, 0.3), (16, 0.7)))), "block", "amber_sand.png")
    save(to_img(textured(PEARL, 11, speckle=0.4, octaves=((4, 0.3), (16, 0.7)))), "block", "pearl_sand.png")
    stone_like("ash_block", ASH, 12, glow=("#1a1818", 8))
    stone_like("ember_rock", EMBER, 13, cracks=6, crack_color="#ff7a1a", glow=("#ffc04d", 5))
    stone_like("rimestone", RIME, 14, cracks=3, crack_color="#f2fbff")
    crystal("frost_crystal", ramp("#7fd4ff", "#9fe3ff", "#c2f0ff", "#e6fbff"), 15, alpha=200)
    crystal("mana_crystal_block", ramp("#5a2fd6", "#7a4cf0", "#4fc3ff", "#8fe9ff", "#e0d4ff"), 16, alpha=215)
    for i, wood in enumerate(WOODS):
        log(wood, 20 + i)
        planks(wood, 30 + i)
        leaves(wood, 40 + i)
        sapling(wood)
    mushroom_blocks()
    flower("starbloom", "#fff6c2", "#ffd54a", shape="star")
    flower("moonpetal", "#bcd8ff", "#ffffff", shape="crescent")
    flower("emberlily", "#ff5a1f", "#ffd23f", stem="#5a3a1a", stem_dark="#3e2610", shape="lily")
    flower("frostbell", "#d8f4ff", "#7fd4ff", stem="#4a8fa8", stem_dark="#2f6a80", shape="bell")
    flower("mana_blossom", "#b06bff", "#7df9ff", shape="star")
    mushroom_small("glowcap", "#2f7cf0", "#b8fbff", "#d6cfe2")
    fern("whisperfern", "#2fb0a8", "#1b7a76", "#b8fff4")
    ore("mana_crystal_ore", dusk, ramp("#5a2fd6", "#7a4cf0", "#4fc3ff", "#bff4ff"), 50, shape="shards")
    ore("mithril_ore", dusk, MITHRIL[2:], 51)
    ore("sunstone_ore", dusk, ramp("#d6731a", "#f29a1f", "#ffc23d", "#fff09a"), 52, shape="shards")
    metal = bevel(textured(MITHRIL[2:], 53, octaves=((2, 0.6), (4, 0.4))), 1.3, 0.7)
    metal[3, 3:13] = metal[12, 3:13] = metal[3:13, 3] = metal[3:13, 12] = MITHRIL[1]
    save(to_img(metal), "block", "mithril_block.png")
    arcane_core()


# ---------------------------------------------------------------- items

def item_shard(name, palette):
    px = []
    rows = [(7, 8), (6, 9), (6, 9), (5, 9), (5, 10), (5, 10), (4, 10), (4, 10), (5, 10), (5, 9), (6, 9), (6, 8)]
    for i, (a, b) in enumerate(rows):
        y = 2 + i
        for x in range(a, b + 1):
            shade = 3 if x <= a + 1 else 1 if x >= b else 2
            if y < 5:
                shade = min(4, shade + 1)
            px.append((x + (i // 4), y, "#%02x%02x%02x" % tuple(int(v) for v in palette[min(len(palette) - 1, shade)])))
    px += [(7, 3, "#ffffff"), (8, 5, "#ffffff")]
    sprite(name, px, "item")


def item_ingot(name, palette):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = ["#%02x%02x%02x" % tuple(int(v) for v in col) for col in palette]
    d.polygon([(2, 9), (6, 5), (14, 5), (10, 9)], fill=c[4])
    d.polygon([(2, 9), (10, 9), (10, 12), (2, 12)], fill=c[2])
    d.polygon([(10, 9), (14, 5), (14, 8), (10, 12)], fill=c[1])
    d.line([(3, 9), (9, 9)], fill=c[5])
    d.line([(6, 6), (12, 6)], fill=c[5])
    save(img, "item", name + ".png")


def item_raw(name, palette):
    rng = np.random.default_rng(9)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - 7.5) / 5.5, (y - 8) / 4.5) + (rng.random() - 0.5) * 0.25
            if d < 1.0:
                shade = palette[min(len(palette) - 1, int((1.1 - d) * 3 + rng.random() * 1.5))]
                img.putpixel((x, y), tuple(int(v) for v in shade) + (255,))
    save(img, "item", name + ".png")


def item_dust(name, color, sparkle):
    rng = np.random.default_rng(11)
    px = []
    for y in range(8, 15):
        w = (y - 7)
        for x in range(8 - w, 8 + w):
            if rng.random() < 0.8:
                px.append((x, y, color))
    px += [(int(rng.integers(3, 13)), int(rng.integers(5, 14)), sparkle) for _ in range(6)]
    sprite(name, px, "item")


def item_heart():
    px = []
    for y in range(3, 14):
        for x in range(2, 14):
            nx, ny = (x - 7.5) / 6, (y - 6.5) / 6
            if (nx * nx + ny * ny - 0.3) ** 3 - nx * nx * ny ** 3 * 1.5 < 0:
                shade = "#9d4edd" if x < 8 else "#7b2cbf"
                if y < 6 and x in (4, 5, 10):
                    shade = "#e0aaff"
                px.append((x, 15 - y, shade))
    px += [(7, 8, "#ffffff"), (8, 8, "#f3d9ff")]
    sprite("archmage_heart", px, "item")


def item_staff(name, shaft, shaft_dark, orb, orb_light, big):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(12):
        x, y = 1 + i, 14 - i
        img.putpixel((x, y), hexrgb(shaft) + (255,))
        if i < 11:
            img.putpixel((x + 1, y), hexrgb(shaft_dark) + (255,))
    cx, cy = (12, 3) if big else (12, 3)
    r = 2.6 if big else 1.7
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r:
                img.putpixel((x, y), hexrgb(orb_light if d < r * 0.45 else orb) + (255,))
    if big:
        for x, y in [(9, 3), (12, 0), (15, 3), (12, 6)]:
            img.putpixel((x, y), hexrgb("#f2d16b") + (255,))
    save(img, "item", name + ".png")


def item_potion():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([6, 1, 9, 2], fill=hexrgb("#8a5a2b"))
    d.rectangle([6, 3, 9, 5], fill=hexrgb("#cfe8ff") + (180,))
    d.ellipse([3, 5, 12, 14], fill=hexrgb("#cfe8ff") + (200,))
    d.ellipse([4, 7, 11, 13], fill=hexrgb("#3d6bff"))
    d.ellipse([5, 8, 8, 10], fill=hexrgb("#9db4ff"))
    img.putpixel((9, 11), hexrgb("#c7f0ff") + (255,))
    save(img, "item", "mana_potion.png")


def item_starfruit():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5
        r = 6.5 if i % 2 == 0 else 3.0
        pts.append((7.5 + math.cos(a) * r, 8.5 + math.sin(a) * r))
    d.polygon(pts, fill=hexrgb("#ffd23f"), outline=hexrgb("#d6941f"))
    d.polygon([(7.5, 4), (9, 8), (7.5, 11), (6, 8)], fill=hexrgb("#fff3a3"))
    img.putpixel((7, 1), hexrgb("#4a8f2a") + (255,))
    save(img, "item", "starfruit.png")


def item_berries():
    px = []
    for cx, cy in [(5, 8), (9, 7), (7, 11), (11, 11), (4, 12)]:
        for y in range(cy - 2, cy + 2):
            for x in range(cx - 2, cx + 2):
                if math.hypot(x - cx + 0.5, y - cy + 0.5) < 1.9:
                    px.append((x, y, "#5b7cff" if x < cx else "#3a4fd6"))
        px.append((cx - 1, cy - 1, "#d4e2ff"))
    px += [(8, 2, "#2f8f6a"), (8, 3, "#2f8f6a"), (7, 4, "#2f8f6a"), (9, 4, "#2f8f6a"), (6, 5, "#2f8f6a"), (10, 5, "#2f8f6a")]
    sprite("moonberries", px, "item")


def item_stew():
    bowl = vanilla("item", "bowl.png") if VANILLA else Image.new("RGBA", (16, 16))
    img = bowl.copy()
    d = ImageDraw.Draw(img)
    d.ellipse([3, 5, 12, 9], fill=hexrgb("#3fb8ff"))
    for x, y in [(5, 6), (8, 7), (10, 6), (7, 5)]:
        img.putpixel((x, y), hexrgb("#d9fbff") + (255,))
    save(img, "item", "glowcap_stew.png")


def items():
    item_shard("mana_shard", ramp("#3a1fa8", "#5a2fd6", "#7a4cf0", "#4fc3ff", "#bff4ff"))
    item_shard("sunstone_shard", ramp("#a34a10", "#d6731a", "#f29a1f", "#ffc23d", "#fff09a"))
    item_raw("raw_mithril", MITHRIL)
    item_ingot("mithril_ingot", MITHRIL)
    item_dust("arcane_dust", "#9d4edd", "#e0aaff")
    item_heart()
    item_staff("apprentice_staff", "#8a5a2b", "#5e3c1a", "#4fc3ff", "#d9fbff", False)
    item_staff("archmage_staff", "#2b1c37", "#1a0f22", "#9d4edd", "#f3d9ff", True)
    item_potion()
    item_starfruit()
    item_berries()
    item_stew()


# ---------------------------------------------------------------- recolored from vanilla

def from_vanilla():
    mithril_ramp = [tuple(int(v) for v in c) for c in MITHRIL]
    for tool in ["sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots"]:
        src = vanilla("item", f"iron_{tool}.png")
        a = np.array(src).astype(np.float64)
        out = a.copy()
        for y in range(16):
            for x in range(16):
                r, g, b, al = a[y, x]
                if al == 0:
                    continue
                h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
                if s < 0.2:  # the metal part (iron is grey); handles stay as they are
                    out[y, x, :3] = mithril_ramp[min(5, int(v * 6.2))]
        save(Image.fromarray(out.astype(np.uint8), "RGBA"), "item", f"mithril_{tool}.png")
    for layer in ["humanoid", "humanoid_leggings"]:
        save(recolor(vanilla("entity", "equipment", layer, "iron.png"), ramp_colors=mithril_ramp), "entity", "equipment", layer, "mithril.png")

    save(recolor(vanilla("entity", "iron_golem", "iron_golem.png"), hue=0.52, sat=0.55, val=1.05), "entity", "crystal_golem.png")
    shade = recolor(vanilla("entity", "enderman", "enderman.png"), hue=0.75, sat=0.6, val=2.2)
    save(shade, "entity", "shade.png")
    moss = [hexrgb(c) for c in ["#1f1426", "#2e1f36", "#2f5a3e", "#3f7a4f", "#5aa86a", "#8fd88a", "#c6f2a8"]]
    save(recolor(vanilla("entity", "cow", "temperate_cow.png"), ramp_colors=moss), "entity", "mossback.png")
    save(recolor(vanilla("entity", "blaze.png"), hue=0.04, sat=1.0, val=1.25), "entity", "ember_imp.png")
    save(recolor(vanilla("entity", "skeleton", "stray.png"), hue=0.53, sat=0.75, val=1.25), "entity", "frost_wraith.png")
    save(recolor(vanilla("entity", "illager", "evoker.png"), hue_shift=0.62, sat=0.75, val=0.95), "entity", "archmage.png")

    eggs = {"crystal_golem": ("iron_golem", dict(hue=0.52, sat=0.6)), "shade": ("enderman", dict(hue=0.75, sat=0.6, val=1.8)),
            "mossback": ("cow", dict(hue=0.33, sat=0.5)), "ember_imp": ("blaze", dict(hue=0.04, sat=1.0, val=1.2)),
            "frost_wraith": ("stray", dict(hue=0.53, sat=0.75, val=1.2)), "archmage": ("evoker", dict(hue_shift=0.62, sat=0.75))}
    for mob, (base, args) in eggs.items():
        save(recolor(vanilla("item", f"{base}_spawn_egg.png"), **args), "item", f"{mob}_spawn_egg.png")


def icon():
    img = Image.new("RGBA", (128, 128), hexrgb("#1a0b2e") + (255,))
    d = ImageDraw.Draw(img)
    for r in range(60, 0, -4):
        t = r / 60
        c = tuple(int(a * t + b * (1 - t)) for a, b in zip(hexrgb("#3a1f6e"), hexrgb("#7df9ff")))
        d.ellipse([64 - r, 64 - r, 64 + r, 64 + r], fill=c)
    d.polygon([(64, 14), (78, 52), (116, 64), (78, 76), (64, 114), (50, 76), (12, 64), (50, 52)], fill=hexrgb("#f3d9ff"))
    d.ellipse([52, 52, 76, 76], fill=hexrgb("#ffffff"))
    p = ROOT / "eldoria" / "icon.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


if __name__ == "__main__":
    blocks()
    items()
    icon()
    if VANILLA:
        from_vanilla()
    print("textures written to", OUT)
