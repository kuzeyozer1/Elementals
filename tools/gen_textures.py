"""Draws the mod's placeholder textures. Run from the repository root: python3 tools/gen_textures.py"""
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'elementals', 'textures')
ELEMENTS = {
    # dark, mid, light
    'fire': ((120, 20, 10), (230, 80, 20), (255, 200, 60)),
    'wind': ((120, 160, 200), (205, 230, 250), (255, 255, 255)),
    'water': ((20, 60, 150), (40, 120, 220), (130, 205, 255)),
    'lightning': ((140, 100, 10), (240, 200, 30), (255, 250, 180)),
    'earth': ((70, 50, 25), (90, 140, 50), (160, 210, 100)),
}
OUTLINE = (30, 25, 25, 255)


def save(img, *path):
    full = os.path.join(ROOT, *path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)


def rgba(c, a=255):
    return (c[0], c[1], c[2], a)


def mix(c1, c2, t):
    return tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(3))


def jitter(c, rng, amount=18):
    return tuple(max(0, min(255, v + rng.randint(-amount, amount))) for v in c)


def from_grid(grid, palette):
    img = Image.new('RGBA', (len(grid[0]), len(grid)), (0, 0, 0, 0))
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            if ch in palette:
                img.putpixel((x, y), palette[ch])
    return img


def noise_fill(w, h, colors, seed, amount=20):
    rng = random.Random(seed)
    img = Image.new('RGBA', (w, h))
    for y in range(h):
        for x in range(w):
            img.putpixel((x, y), rgba(jitter(colors[rng.randrange(len(colors))], rng, amount)))
    return img


# ---------------------------------------------------------------- blocks
def element_block(name, dark, mid, light, seed):
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            inner = x in (1, 14) or y in (1, 14)
            if edge:
                c = dark
            elif inner:
                c = light
            else:
                d = abs(x - 7.5) + abs(y - 7.5)
                c = mix(light, mid, min(1.0, d / 7.0))
                c = jitter(c, rng, 12)
            img.putpixel((x, y), rgba(c))
    save(img, 'block', name + '.png')


def elemental_ore():
    rng = random.Random(7)
    img = noise_fill(16, 16, [(125, 125, 125), (115, 115, 115), (135, 135, 135)], 3, 8)
    spots = [(3, 3), (11, 2), (7, 7), (2, 11), (12, 11)]
    for (sx, sy), (_, (dark, mid, light)) in zip(spots, ELEMENTS.items()):
        for dx, dy, c in [(0, 0, mid), (1, 0, light), (0, 1, mid), (1, 1, dark)]:
            img.putpixel((sx + dx, sy + dy), rgba(c))
    save(img, 'block', 'elemental_ore.png')


def portal(name, c1, c2, alpha):
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            ang = math.atan2(y - 7.5, x - 7.5)
            r = math.hypot(x - 7.5, y - 7.5)
            t = (math.sin(ang * 3 + r * 0.9) + 1) / 2
            img.putpixel((x, y), rgba(mix(c1, c2, t), alpha))
    save(img, 'block', name + '.png')


def temple_core(element, dark, mid, light):
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            frame = x in (0, 1, 14, 15) or y in (0, 1, 14, 15)
            c = (40, 35, 45) if frame else dark
            if not frame and abs(x - 7.5) + abs(y - 7.5) < 5:
                c = mix(light, mid, (abs(x - 7.5) + abs(y - 7.5)) / 5)
            img.putpixel((x, y), rgba(c))
    save(img, 'block', f'temple_core_{element}.png')


# ---------------------------------------------------------------- items
SWORD = [
    "................",
    ".............ooo",
    "............obbo",
    "...........obao.",
    "..........obao..",
    ".........obao...",
    "........obao....",
    ".......obao.....",
    "..oo..obao......",
    "..ogoobao.......",
    "...oggao........",
    "....ogg.........",
    "...ohoogo.......",
    "..oho..oo.......",
    ".oho............",
    ".oo.............",
]
MACE = [
    "................",
    "..........oooo..",
    ".........obbbbo.",
    "........obaaaabo",
    "........obaaaabo",
    "........obaaaabo",
    ".........obaabo.",
    "........ogoooo..",
    ".......ogo......",
    "......oho.......",
    ".....oho........",
    "....oho.........",
    "...oho..........",
    "..oho...........",
    "..oo............",
    "................",
]
TRIDENT = [
    "................",
    ".........b...b..",
    "........oao.oao.",
    ".........oao.ao.",
    "..........oaaao.",
    "..........oaaoo.",
    ".........oaaoao.",
    "........oaao.ob.",
    ".......oao......",
    "......oao.......",
    ".....oao........",
    "....oao.........",
    "...oao..........",
    "..oao...........",
    "..oo............",
    "................",
]
GEM = [
    "................",
    "................",
    "................",
    ".....oooooo.....",
    "....obbbbaao....",
    "...obbbaaaado...",
    "..obbaaaaaaddo..",
    "..oaaaaaaaaddo..",
    "...oaaaaaaddo...",
    "....oaaaaddo....",
    ".....oaaddo.....",
    "......oado......",
    ".......oo.......",
    "................",
    "................",
    "................",
]
POTION = [
    "................",
    "......oooo......",
    "......owwo......",
    ".......ow.......",
    "......owwo......",
    ".....ow..wo.....",
    "....ow....wo....",
    "...ow......wo...",
    "...oaaaaaaaao...",
    "..oabbaaaaaaao..",
    "..oabaaaaaaado..",
    "..oaaaaaaaaddo..",
    "...oaaaaaaddo...",
    "....oaaaaddo....",
    ".....oooooo.....",
    "................",
]
STICK = [
    "................",
    "................",
    "............ob..",
    "...........oab..",
    "..........oao...",
    ".........oao....",
    "........oao.....",
    ".......oao......",
    "......oao.......",
    ".....oao........",
    "....oao.........",
    "...oao..........",
    "..oao...........",
    "..oo............",
    "................",
    "................",
]
HELMET = [
    "................",
    "................",
    "................",
    "....oooooooo....",
    "...obbbbbbaao...",
    "..obaaaaaaaado..",
    "..obaaaaaaaado..",
    "..oao......ado..",
    "..oao......ado..",
    "..ooo......ooo..",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
]
CHESTPLATE = [
    "................",
    "..oooo....oooo..",
    ".obbao....oaddo.",
    ".obaaoooooaaddo.",
    ".obaaaaaaaaaado.",
    ".oooaaaaaaaaooo.",
    "...obaaaaaaado..",
    "...obaaaaaaado..",
    "...obaaaaaaado..",
    "...obaaaaaaado..",
    "...obaaaaaaado..",
    "...oaaaaaaaado..",
    "...oooooooooooo.",
    "................",
    "................",
    "................",
]
LEGGINGS = [
    "................",
    "...oooooooooo...",
    "...obbbbbaado...",
    "...obaaaaaado...",
    "...obaaooaado...",
    "...obao..oado...",
    "...obao..oado...",
    "...obao..oado...",
    "...obao..oado...",
    "...obao..oado...",
    "...obao..oado...",
    "...oooo..oooo...",
    "................",
    "................",
    "................",
    "................",
]
BOOTS = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "...oooo..oooo...",
    "...obao..oado...",
    "...obao..oado...",
    "...obao..oado...",
    "..obaao..oaado..",
    ".obaaao..oaaado.",
    ".oooooo..oooooo.",
    "................",
    "................",
    "................",
    "................",
]


def item(name, grid, dark, mid, light, extra=None):
    palette = {'o': OUTLINE, 'a': rgba(mid), 'b': rgba(light), 'd': rgba(dark)}
    if extra:
        palette.update(extra)
    save(from_grid(grid, palette), 'item', name + '.png')


def bow(name, pull):
    dark, mid, light = ELEMENTS['lightning']
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    # Wood arc bulging towards the top-left, from (1,14) to (14,1).
    for i in range(80):
        t = i / 79
        ang = math.pi * (1.0 + 0.5 * t)
        x = 15 + 13.5 * math.cos(ang) * 1.0
        y = 15 + 13.5 * math.sin(ang) * 1.0
        x, y = int(round(x)), int(round(y))
        if 0 <= x < 16 and 0 <= y < 16:
            img.putpixel((x, y), rgba(mid))
            if x + 1 < 16 and y + 1 < 16:
                img.putpixel((x + 1, y + 1), rgba(dark))
    # String; when pulling it is drawn back towards the bottom-right.
    a, b = (2, 15), (15, 2)
    mid_pt = (8.5 + pull * 1.5, 8.5 + pull * 1.5)
    for seg in [(a, mid_pt), (mid_pt, b)]:
        for i in range(30):
            t = i / 29
            x = int(round(seg[0][0] + (seg[1][0] - seg[0][0]) * t))
            y = int(round(seg[0][1] + (seg[1][1] - seg[0][1]) * t))
            if 0 <= x < 16 and 0 <= y < 16 and img.getpixel((x, y))[3] == 0:
                img.putpixel((x, y), (235, 235, 235, 255))
    if pull > 0:
        # Arrow pointing to the top-left.
        sx, sy = int(mid_pt[0]), int(mid_pt[1])
        for i in range(9):
            x, y = sx - i, sy - i
            if 0 <= x < 16 and 0 <= y < 16:
                img.putpixel((x, y), (120, 85, 50, 255))
        tip = (sx - 9, sy - 9)
        for dx, dy in [(0, 0), (1, 0), (0, 1)]:
            x, y = tip[0] + dx, tip[1] + dy
            if 0 <= x < 16 and 0 <= y < 16:
                img.putpixel((x, y), rgba(light))
    save(img, 'item', name + '.png')


# ---------------------------------------------------------------- gui
ICONS = {
    'fire': [
        "................",
        ".......a........",
        "......aa........",
        "......aaa.......",
        ".....aaba...a...",
        "....aabba..aa...",
        "....abbba.aaa...",
        "...aabbbbaaba...",
        "...abbccbbbba...",
        "..aabcccbbbaa...",
        "..abbcccccbba...",
        "..abccccccbba...",
        "..abccccccbba...",
        "...abccccbba....",
        "....aabbbaa.....",
        "................",
    ],
    'wind': [
        "................",
        "................",
        "......aaaa......",
        "....aa....a.....",
        "...a.......a....",
        "..........a.....",
        ".bbbbbbbbb......",
        "................",
        "...bbbbbbbbbbb..",
        "..............b.",
        "..............b.",
        ".bbbbbbbbbbbbb..",
        "................",
        "....aaaaaaa.....",
        "...........a....",
        "..........a.....",
    ],
    'water': [
        "................",
        ".......a........",
        "......aaa.......",
        "......aaa.......",
        ".....aaaaa......",
        ".....aaaaa......",
        "....aaaaaaa.....",
        "...aacaaaaaa....",
        "...acaaaaaaa....",
        "..aacaaaaaaab...",
        "..aacaaaaaaab...",
        "..aaaaaaaaaab...",
        "...aaaaaaaab....",
        "....aaaaabb.....",
        "......bbb.......",
        "................",
    ],
    'lightning': [
        "................",
        ".........aaaa...",
        "........aaaa....",
        ".......aaaa.....",
        "......aaaa......",
        ".....aaaa.......",
        "....aaaaaaaa....",
        "...cccccccaa....",
        "........aaa.....",
        ".......aaa......",
        "......aaa.......",
        ".....aa.........",
        "....aa..........",
        "...a............",
        "..a.............",
        "................",
    ],
    'earth': [
        "................",
        "................",
        "...........bb...",
        "........bbbbb...",
        "......bbbabbb...",
        ".....bbbabbbb...",
        "....bbbabbbb....",
        "....bbabbbbb....",
        "....babbbbb.....",
        "....abbbbb......",
        "...a.bbb........",
        "..a.............",
        ".cccccccccccccc.",
        ".cddcccddcccdcc.",
        ".cccccccccccccc.",
        "................",
    ],
}


def icons():
    for e, grid in ICONS.items():
        dark, mid, light = ELEMENTS[e]
        palette = {'a': rgba(mid), 'b': rgba(light if e != 'earth' else mid), 'c': rgba(light), 'd': rgba(dark)}
        if e == 'wind':
            palette = {'a': rgba((170, 210, 240)), 'b': rgba((240, 250, 255))}
        if e == 'earth':
            palette = {'a': rgba((60, 110, 40)), 'b': rgba((100, 180, 70)), 'c': rgba((110, 80, 45)), 'd': rgba((80, 55, 30))}
        if e == 'water':
            palette['c'] = rgba((230, 245, 255))
            palette['b'] = rgba(dark)
        save(from_grid(grid, palette), 'gui', 'element', e + '.png')

    slot = Image.new('RGBA', (22, 22), (0, 0, 0, 0))
    for y in range(22):
        for x in range(22):
            if x in (0, 21) or y in (0, 21):
                slot.putpixel((x, y), (20, 20, 20, 230))
            elif x == 1 or y == 1:
                slot.putpixel((x, y), (200, 200, 200, 220))
            elif x == 20 or y == 20:
                slot.putpixel((x, y), (90, 90, 90, 220))
            else:
                slot.putpixel((x, y), (40, 40, 48, 150))
    save(slot, 'gui', 'element_slot.png')


# ---------------------------------------------------------------- entities and armor
def entities():
    save(noise_fill(64, 32, [(235, 240, 250), (220, 228, 245), (250, 252, 255)], 11, 6), 'entity', 'cloud_sheep.png')
    save(noise_fill(32, 32, [(140, 205, 255), (200, 235, 255), (90, 160, 230)], 12, 10), 'entity', 'sky_glider.png')
    save(noise_fill(64, 32, [(60, 110, 220), (110, 170, 255), (240, 230, 90)], 13, 12), 'entity', 'storm_wisp.png')
    save(noise_fill(64, 32, [(250, 230, 60), (255, 250, 190), (200, 160, 20)], 14, 10), 'entity', 'spark.png')
    save(noise_fill(128, 128, [(55, 60, 72), (70, 76, 90), (45, 48, 58), (240, 210, 60)], 15, 8), 'entity', 'storm_golem.png')
    earth = [(80, 60, 35), (95, 135, 55), (70, 110, 45), (110, 85, 50)]
    save(noise_fill(64, 32, earth, 16, 10), 'models', 'armor', 'earth_layer_1.png')
    save(noise_fill(64, 32, earth, 17, 10), 'models', 'armor', 'earth_layer_2.png')


def icon():
    img = Image.new('RGBA', (128, 128), (25, 25, 35, 255))
    for i, (e, (dark, mid, light)) in enumerate(ELEMENTS.items()):
        ang = -math.pi / 2 + i * 2 * math.pi / 5
        cx, cy = 64 + 36 * math.cos(ang), 64 + 36 * math.sin(ang)
        for y in range(128):
            for x in range(128):
                r = math.hypot(x - cx, y - cy)
                if r < 20:
                    img.putpixel((x, y), rgba(mix(light, mid, r / 20)))
    full = os.path.join(ROOT, '..', 'icon.png')
    img.save(full)


# ---------------------------------------------------------------- dimension blocks
def bricks(name, mortar, brick, seed):
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            row = y // 4
            off = 4 if row % 2 else 0
            edge = y % 4 == 3 or (x + off) % 8 == 7
            img.putpixel((x, y), rgba(jitter(mortar if edge else brick, rng, 8)))
    save(img, 'block', name + '.png')


def polished(name, border, inner, seed):
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            img.putpixel((x, y), rgba(jitter(border if edge else inner, rng, 5)))
    save(img, 'block', name + '.png')


def grass_side(name, top, dirt, seed):
    rng = random.Random(seed)
    img = noise_fill(16, 16, dirt, seed, 8)
    for x in range(16):
        depth = 3 + rng.randint(0, 2)
        for y in range(depth):
            img.putpixel((x, y), rgba(jitter(top[rng.randrange(len(top))], rng, 8)))
    save(img, 'block', name + '.png')


def log(name, bark, ring, core, seed):
    rng = random.Random(seed)
    side = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            stripe = (x * 7 + rng.randint(0, 2)) % 5 == 0
            side.putpixel((x, y), rgba(jitter(mix(bark, (0, 0, 0), 0.2) if stripe else bark, rng, 8)))
    save(side, 'block', name + '.png')
    top = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            r = max(abs(x - 7.5), abs(y - 7.5))
            c = bark if r > 6.5 else (ring if int(r) % 2 else core)
            top.putpixel((x, y), rgba(jitter(c, rng, 6)))
    save(top, 'block', name + '_top.png')


def planks(name, base, seed):
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            seam = y % 4 == 3 or (y // 4 % 2 == 0 and x == 7) or (y // 4 % 2 == 1 and x == 15)
            img.putpixel((x, y), rgba(jitter(mix(base, (0, 0, 0), 0.3) if seam else base, rng, 7)))
    save(img, 'block', name + '.png')


def leaves(name, colors, seed):
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if rng.random() < 0.78:
                img.putpixel((x, y), rgba(jitter(colors[rng.randrange(len(colors))], rng, 10)))
    save(img, 'block', name + '.png')


def glass(name, frame, tint, alpha):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                img.putpixel((x, y), rgba(frame, 230))
            elif (x - y) in (3, 4) or (x - y) in (-6,):
                img.putpixel((x, y), rgba(mix(tint, (255, 255, 255), 0.6), alpha + 60))
            else:
                img.putpixel((x, y), rgba(tint, alpha))
    save(img, 'block', name + '.png')


def crystal(name, dark, light, seed):
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            facet = ((x + y) // 4 + (x - y) // 4) % 2
            img.putpixel((x, y), rgba(jitter(light if facet else dark, rng, 12)))
    save(img, 'block', name + '.png')


def charged(name, stone, vein, seed):
    rng = random.Random(seed)
    img = noise_fill(16, 16, [stone], seed, 10)
    x = rng.randint(2, 13)
    for y in range(16):
        img.putpixel((x, y), rgba(vein))
        if 0 < x < 15 and rng.random() < 0.3:
            img.putpixel((x + 1, y), rgba(mix(vein, (255, 255, 255), 0.5)))
        x = max(1, min(14, x + rng.choice((-1, 0, 1))))
    for _ in range(6):
        img.putpixel((rng.randrange(16), rng.randrange(16)), rgba(vein))
    save(img, 'block', name + '.png')


FLOWER = [
    "................",
    "................",
    "......b..b......",
    ".....bab.bab....",
    "......bbabb.....",
    ".....babcbab....",
    "......bbabb.....",
    ".....bab.bab....",
    "......b.g.b.....",
    "........g.......",
    ".......gg.......",
    "......g.g.gg....",
    ".....gg.g.g.....",
    "........g.......",
    "........g.......",
    "................",
]
SHRUB = [
    "................",
    "................",
    "..y.........y...",
    "...b.......b....",
    "....b..y..b.....",
    ".y...b.b.b...y..",
    "..b...bbb...b...",
    "...bb..b..bb....",
    ".....b.b.b......",
    "......bbb.......",
    ".......b........",
    ".......b........",
    "......bb........",
    ".......b........",
    ".......b........",
    "................",
]
FLINT_AND_COPPER = [
    "................",
    "................",
    "..........oo....",
    ".........obbo...",
    "........obaado..",
    "........obaado..",
    ".........oaddo..",
    "..........oo....",
    "..oooo..........",
    ".occcco.........",
    "occeeeco........",
    "oceo..oco.......",
    "oco....oco......",
    "oco.....o.......",
    ".o..............",
    "................",
]


def dimension_blocks():
    # Aether
    aether_green = [(140, 220, 160), (120, 205, 150), (165, 235, 180)]
    aether_dirt = [(205, 200, 215), (190, 185, 205), (215, 212, 225)]
    save(noise_fill(16, 16, aether_green, 101, 8), 'block', 'aether_grass_top.png')
    grass_side('aether_grass_side', aether_green, aether_dirt, 102)
    save(noise_fill(16, 16, aether_dirt, 103, 8), 'block', 'aether_dirt.png')
    save(noise_fill(16, 16, [(225, 225, 232), (210, 212, 222), (236, 236, 242)], 104, 6), 'block', 'holystone.png')
    polished('polished_holystone', (190, 192, 205), (232, 232, 240), 105)
    bricks('holystone_bricks', (175, 178, 192), (228, 228, 236), 106)
    log('skyroot_log', (175, 165, 120), (215, 205, 160), (235, 228, 190), 107)
    planks('skyroot_planks', (225, 215, 165), 108)
    leaves('skyroot_leaves', [(150, 215, 235), (120, 195, 225), (180, 230, 245)], 109)
    crystal('sky_crystal', (110, 185, 240), (200, 240, 255), 110)
    glass('sky_glass', (170, 215, 245), (190, 230, 255), 70)
    save(from_grid(FLOWER, {'a': (255, 230, 120, 255), 'b': (150, 205, 255, 255), 'c': (255, 255, 255, 255), 'g': (90, 170, 110, 255)}), 'block', 'skybloom.png')
    # Lightning Dimension
    storm_dirt = [(70, 66, 72), (60, 57, 64), (82, 78, 84)]
    storm_top = [(85, 92, 82), (75, 82, 72), (98, 104, 92)]
    save(noise_fill(16, 16, storm_top, 111, 8), 'block', 'storm_soil_top.png')
    grass_side('storm_soil_side', storm_top, storm_dirt, 112)
    save(noise_fill(16, 16, storm_dirt, 113, 8), 'block', 'storm_dirt.png')
    save(noise_fill(16, 16, [(58, 60, 72), (50, 52, 64), (66, 68, 80)], 114, 6), 'block', 'storm_stone.png')
    polished('polished_storm_stone', (42, 44, 54), (70, 72, 86), 115)
    bricks('storm_stone_bricks', (38, 40, 50), (68, 70, 84), 116)
    charged('charged_stone', (60, 62, 74), (255, 225, 60), 117)
    save(noise_fill(16, 16, [(120, 118, 128), (108, 106, 118), (132, 130, 140)], 118, 8), 'block', 'storm_sand.png')
    glass('fulgurite_glass', (200, 180, 90), (240, 220, 120), 90)
    save(from_grid(SHRUB, {'b': (90, 85, 95, 255), 'y': (255, 225, 60, 255)}), 'block', 'storm_shrub.png')
    save(from_grid(FLINT_AND_COPPER, {'o': OUTLINE, 'a': (70, 70, 80, 255), 'b': (120, 120, 130, 255), 'd': (40, 40, 48, 255),
                                      'c': (215, 125, 75, 255), 'e': (240, 165, 110, 255)}), 'item', 'flint_and_copper.png')


if __name__ == '__main__':
    elemental_ore()
    for i, (e, (dark, mid, light)) in enumerate(ELEMENTS.items()):
        element_block(f'{e}_block', dark, mid, light, i)
        temple_core(e, dark, mid, light)
        item(f'{e}_ore', GEM, dark, mid, light)
        item(f'{e}_potion', POTION, dark, mid, light, {'w': (210, 230, 240, 160)})
    portal('aether_portal', (150, 210, 255), (255, 255, 255), 190)
    portal('lightning_portal', (90, 40, 150), (255, 230, 60), 190)

    stick = from_grid(STICK, {'o': OUTLINE, 'a': (180, 140, 255, 255), 'b': (255, 240, 160, 255)})
    save(stick, 'item', 'elemental_stick.png')
    item('fire_sword', SWORD, *ELEMENTS['fire'], {'g': (200, 160, 40, 255), 'h': (90, 50, 30, 255)})
    item('wind_mace', MACE, *ELEMENTS['wind'], {'g': (150, 150, 160, 255), 'h': (90, 70, 50, 255)})
    item('water_trident', TRIDENT, *ELEMENTS['water'])
    bow('lightning_bow', 0)
    for i in range(3):
        bow(f'lightning_bow_pulling_{i}', i + 1)
    for name, grid in [('earth_helmet', HELMET), ('earth_chestplate', CHESTPLATE), ('earth_leggings', LEGGINGS), ('earth_boots', BOOTS)]:
        item(name, grid, *ELEMENTS['earth'])
    icons()
    entities()
    icon()
    dimension_blocks()
    # The shaded weapons, armor icons and worn armor replace the simple versions drawn above.
    import runpy
    runpy.run_path(os.path.join(os.path.dirname(__file__), 'gen_gear_textures.py'), run_name='__main__')
    print('textures done')
