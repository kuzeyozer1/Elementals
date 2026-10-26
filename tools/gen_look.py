"""Draws the textures that change how the game itself looks: the sun, the moon phases, the clouds, the title logo
and its subtitle, and the menu splash texts. They replace the vanilla ones (assets/minecraft).

Run from the repository root: python3 tools/gen_look.py
"""
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent / "src" / "main" / "resources" / "assets" / "minecraft"
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"


def save(img, *path):
    p = ROOT.joinpath(*path)
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


def sun():
    """A big white-gold sun with a pink and teal corona. Black is see-through: the sky adds the colors on top."""
    n = 64
    img = np.zeros((n, n, 3))
    for y in range(n):
        for x in range(n):
            dx, dy = x - 31.5, y - 31.5
            d = math.hypot(dx, dy)
            angle = math.atan2(dy, dx)
            rays = (math.cos(angle * 8) + 1) / 2
            if d < 13:
                img[y, x] = (255, 250, 225)
            elif d < 16:
                img[y, x] = (255, 214, 140)
            elif d < 31:
                t = (31 - d) / 15
                glow = t ** 1.6 * (0.45 + 0.55 * rays)
                img[y, x] = (255 * glow, 120 * glow + 60 * glow * (1 - rays), 200 * glow * rays)
    save(Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB"), "textures", "environment", "celestial", "sun.png")


def moon_disc():
    n = 64
    rng = np.random.default_rng(5)
    base = np.zeros((n, n, 3))
    craters = [(22, 24, 5), (40, 20, 4), (34, 40, 7), (20, 42, 3), (44, 34, 3), (28, 14, 2)]
    for y in range(n):
        for x in range(n):
            d = math.hypot(x - 31.5, y - 31.5)
            if d < 27:
                shade = 0.82 + 0.18 * (1 - d / 27) + (rng.random() - 0.5) * 0.06
                c = np.array([232, 214, 255]) * shade
                for cx, cy, r in craters:
                    cd = math.hypot(x - cx, y - cy)
                    if cd < r:
                        c = c * (0.78 if cd < r - 1 else 0.9)
                base[y, x] = c
            elif d < 30:
                base[y, x] = np.array([150, 110, 220]) * (30 - d) / 3 * 0.6
    return base


def moons():
    disc = moon_disc()
    # Each phase is lit from one side; the dark part shows faintly (earthshine).
    phases = {"full_moon": 1.0, "waning_gibbous": 0.5, "third_quarter": 0.0, "waning_crescent": -0.5, "new_moon": -1.0,
              "waxing_crescent": -0.5, "first_quarter": 0.0, "waxing_gibbous": 0.5}
    for name, k in phases.items():
        img = disc.copy()
        left = name.startswith("wan") or name == "third_quarter"
        for y in range(64):
            for x in range(64):
                nx = (x - 31.5) / 27
                ny = (y - 31.5) / 27
                if nx * nx + ny * ny >= 1:
                    continue
                edge = math.sqrt(max(0.0, 1 - ny * ny))
                terminator = -k * edge
                lit = (nx <= -terminator) if left else (nx >= terminator)
                if k <= -1.0:
                    lit = False
                if not lit:
                    img[y, x] *= 0.13
        save(Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB"), "textures", "environment", "celestial", "moon", name + ".png")


def clouds():
    """Fewer, bigger and rounder clouds than vanilla: clusters of round puffs, tiling at the edges."""
    rng = np.random.default_rng(11)
    n = 256
    mask = np.zeros((n, n), dtype=bool)
    yy, xx = np.mgrid[0:n, 0:n]
    for _ in range(26):
        cx, cy = rng.integers(0, n, 2)
        for _ in range(int(rng.integers(4, 10))):
            px, py = cx + rng.normal(0, 12), cy + rng.normal(0, 8)
            r = rng.uniform(6, 13)
            dx = np.minimum(abs(xx - px), n - abs(xx - px))
            dy = np.minimum(abs(yy - py), n - abs(yy - py))
            mask |= dx * dx + (dy * 1.3) ** 2 < r * r
    out = np.zeros((n, n, 4), dtype=np.uint8)
    out[mask] = (255, 255, 255, 255)
    save(Image.fromarray(out, "RGBA"), "textures", "environment", "clouds.png")


def gradient_text(size, text, font_size, top, bottom, outline, shadow_depth):
    font = ImageFont.truetype(FONT, font_size)
    w, h = size
    mask = Image.new("L", size, 0)
    d = ImageDraw.Draw(mask)
    bbox = d.textbbox((0, 0), text, font=font)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    pos = ((w - tw) // 2 - bbox[0], (h - th) // 2 - bbox[1] - shadow_depth // 2)
    d.text(pos, text, font=font, fill=255)
    m = np.array(mask).astype(np.float64) / 255
    out = np.zeros((h, w, 4))
    # Extruded shadow, like the blocky vanilla logo.
    for i in range(shadow_depth, 0, -1):
        shifted = np.roll(np.roll(m, i, axis=0), i // 2, axis=1)
        dark = np.array([40, 16, 70]) * (0.6 + 0.4 * (1 - i / shadow_depth))
        sel = shifted > 0.5
        out[sel, :3] = dark
        out[sel, 3] = 255
    # Outline.
    grown = np.array(mask.filter(ImageFilter.MaxFilter(9))).astype(np.float64) / 255
    sel = (grown > 0.5) & (m <= 0.5)
    out[sel, :3] = outline
    out[sel, 3] = 255
    # Face: vertical gradient with a faint stone noise and sparkles.
    rng = np.random.default_rng(3)
    ys = np.linspace(0, 1, h)[:, None]
    face = np.array(top)[None, None, :] * (1 - ys[..., None]) + np.array(bottom)[None, None, :] * ys[..., None]
    face = face * (0.92 + 0.08 * rng.random((h, w, 1)))
    sel = m > 0.5
    out[sel, :3] = face[sel]
    out[sel, 3] = 255
    for _ in range(60):
        y, x = rng.integers(0, h), rng.integers(0, w)
        if m[y, x] > 0.5:
            out[max(0, y - 1):y + 2, max(0, x - 1):x + 2, :3] = (255, 255, 255)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")


def logo():
    title = gradient_text((1024, 176), "ELDORIA", 150, top=(196, 160, 255), bottom=(98, 52, 190), outline=(242, 201, 76), shadow_depth=14)
    img = Image.new("RGBA", (1024, 256), (0, 0, 0, 0))
    img.alpha_composite(title, (0, 0))
    save(img, "textures", "gui", "title", "minecraft.png")
    save(img, "textures", "gui", "title", "minceraft.png")
    edition = gradient_text((512, 56), "A  FANTASY  WORLD", 40, top=(255, 236, 160), bottom=(242, 170, 60), outline=(60, 24, 100), shadow_depth=4)
    ed = Image.new("RGBA", (512, 64), (0, 0, 0, 0))
    ed.alpha_composite(edition, (0, 0))
    save(ed, "textures", "gui", "title", "edition.png")


SPLASHES = """Now with 100% more magic!
Mind the Shades!
Glowcaps glow!
The Archmage awaits!
Sky islands above!
Mithril, not iron!
Mana regenerates!
Sneak + use to switch spells!
Duskstone everywhere!
Purple nights!
Crystal clear!
Frost Nova!
Blink!
Spirit wolves!
Starfruit is delicious!
Moonberries for mossbacks!
Beware the Ashen Wastes!
Climb the wizard tower!
Pink clouds!
The moon is bigger here!
Fireflies in the Starfall Plains!
Not your usual Minecraft!
Chain Lightning!
Featherwind!
Where is the stone?
Eldoria!
Arcane!
A fantasy world!
Enchanted!
Made of mana!
""".strip()


def splashes():
    p = ROOT / "texts" / "splashes.txt"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(SPLASHES + "\n")


if __name__ == "__main__":
    sun()
    moons()
    clouds()
    logo()
    splashes()
    print("look written to", ROOT)
