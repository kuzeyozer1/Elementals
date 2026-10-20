"""Draws the shaded weapon, armor icon and worn-armor textures. Run from the repository root: python3 tools/gen_gear_textures.py"""
import math
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'elementals', 'textures')


def save(img, *path):
    full = os.path.join(ROOT, *path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)


def c(rgb, a=255):
    return (rgb[0], rgb[1], rgb[2], a)


class Sprite:
    def __init__(self, size=16):
        self.size = size
        self.px = {}

    def set(self, x, y, color):
        x, y = int(x), int(y)
        if 0 <= x < self.size and 0 <= y < self.size:
            self.px[(x, y)] = color

    def get(self, x, y):
        return self.px.get((int(x), int(y)))

    def bar(self, start, end, half_width, shade, taper=0.0):
        """Fills a thick line. shade(p, s) gives the color from the across offset p (-1..1) and along fraction s (0..1)."""
        (x0, y0), (x1, y1) = start, end
        length = math.hypot(x1 - x0, y1 - y0)
        dx, dy = (x1 - x0) / length, (y1 - y0) / length
        nx, ny = -dy, dx
        for y in range(self.size):
            for x in range(self.size):
                px, py = x + 0.5 - x0, y + 0.5 - y0
                s = px * dx + py * dy
                p = px * nx + py * ny
                if not -0.3 <= s <= length + 0.3:
                    continue
                w = half_width * (1.0 - taper * max(0.0, s / length - 0.6) / 0.4)
                if abs(p) <= w:
                    self.set(x, y, shade(p / max(w, 0.01), s / length))

    def disc(self, cx, cy, r, shade):
        for y in range(self.size):
            for x in range(self.size):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if d <= r:
                    self.set(x, y, shade(x + 0.5 - cx, y + 0.5 - cy, d / r))

    def outline(self, color):
        filled = set(self.px)
        for (x, y) in list(filled):
            for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = (x + ox, y + oy)
                if n not in filled and 0 <= n[0] < self.size and 0 <= n[1] < self.size:
                    self.px[n] = color

    def image(self):
        img = Image.new('RGBA', (self.size, self.size), (0, 0, 0, 0))
        for (x, y), col in self.px.items():
            img.putpixel((x, y), col)
        return img


def three_tone(dark, mid, light, edge_light=0.25):
    def shade(p, s):
        if p > edge_light:
            return c(light)
        if p < -0.45:
            return c(dark)
        return c(mid)
    return shade


# ---------------------------------------------------------------- weapons
def fire_sword():
    s = Sprite()
    # Blade: dark red edge, orange core, yellow cutting edge, white-hot towards the tip.
    def blade(p, t):
        if p > 0.3:
            return c((255, 236, 150)) if t > 0.55 else c((255, 196, 70))
        if p < -0.4:
            return c((150, 28, 12))
        return c((236, 96, 26)) if t < 0.7 else c((250, 150, 40))
    s.bar((4.6, 11.4), (14.2, 1.8), 1.35, blade, taper=0.75)
    # Flames licking off the blade.
    for x, y, col in [(9, 4, (255, 120, 30)), (12, 5, (255, 170, 40)), (7, 7, (255, 120, 30)), (11, 2, (255, 210, 90)), (14, 4, (255, 120, 30))]:
        if s.get(x, y) is None:
            s.set(x, y, c(col))
    # Guard, grip and pommel.
    s.bar((2.4, 9.2), (6.8, 13.6), 0.75, three_tone((150, 100, 20), (220, 170, 45), (255, 225, 110)))
    s.bar((4.0, 12.0), (1.8, 14.2), 0.75, lambda p, t: c((95, 52, 28)) if int(t * 4) % 2 else c((130, 75, 38)))
    s.set(1, 14, c((230, 70, 30)))
    s.set(2, 14, c((230, 70, 30)))
    s.set(1, 13, c((255, 140, 60)))
    s.outline(c((45, 12, 8)))
    save(s.image(), 'item', 'fire_sword.png')


def wind_mace():
    s = Sprite()
    # Handle with leather wraps.
    s.bar((1.8, 14.2), (8.8, 7.2), 0.8, lambda p, t: c((92, 66, 44)) if int(t * 7) % 2 else c((140, 104, 68)))
    # Collar.
    s.bar((7.2, 6.6), (9.4, 8.8), 1.0, three_tone((90, 100, 120), (150, 165, 185), (210, 225, 240)))
    # Head: pale steel with a sky-blue swirl.
    def head(dx, dy, d):
        if d > 0.82:
            return c((95, 120, 150))
        light = (-dx - dy) / 4.0
        base = (190, 215, 235) if light > 0.2 else (150, 180, 210) if light > -0.3 else (115, 145, 180)
        return c(base)
    s.disc(11.2, 4.8, 3.6, head)
    for x, y in [(10, 3), (11, 3), (12, 4), (12, 5), (11, 6), (10, 5)]:
        s.set(x, y, c((240, 250, 255)))
    # Spikes.
    for x, y in [(11, 0), (15, 4), (14, 1), (8, 2)]:
        s.set(x, y, c((205, 225, 245)))
    s.outline(c((30, 40, 60)))
    save(s.image(), 'item', 'wind_mace.png')


def water_trident():
    s = Sprite()
    steel = three_tone((20, 70, 120), (50, 140, 200), (150, 225, 255))
    # Shaft with a prismarine grip.
    s.bar((1.6, 14.4), (10.4, 5.6), 0.7, lambda p, t: c((40, 110, 120)) if t < 0.35 and int(t * 10) % 2 else c((60, 150, 160)) if p < 0.2 else c((120, 210, 210)))
    # Crossbar and three prongs.
    s.bar((8.0, 4.4), (11.6, 8.0), 0.7, steel)
    s.bar((10.0, 6.0), (14.6, 1.4), 0.75, steel, taper=0.6)
    s.bar((8.2, 4.6), (10.4, 0.8), 0.6, steel, taper=0.7)
    s.bar((11.4, 7.8), (15.2, 5.6), 0.6, steel, taper=0.7)
    s.set(14, 1, c((220, 250, 255)))
    s.outline(c((10, 30, 55)))
    save(s.image(), 'item', 'water_trident.png')


def lightning_bow(name, pull):
    s = Sprite()
    # Limbs: dark wood with gold bands, curving from the bottom-left to the top-right through the top-left.
    pts = []
    for i in range(60):
        a = math.pi * (1.0 + 0.5 * i / 59)
        pts.append((15.0 + 13.0 * math.cos(a), 15.0 + 13.0 * math.sin(a)))
    for i, (x, y) in enumerate(pts):
        t = i / 59
        band = abs(t - 0.5) < 0.06 or t < 0.06 or t > 0.94
        col = (240, 200, 40) if band else (95, 60, 35) if i % 3 == 0 else (125, 82, 45)
        s.set(x, y, c(col))
        s.set(x + 0.7, y + 0.7, c((70, 45, 25)) if not band else c((180, 140, 20)))
    # Lightning charge on the grip.
    for x, y in [(4, 5), (5, 4), (5, 5)]:
        s.set(x, y, c((255, 245, 150)))
    # String, pulled back towards the bottom-right while drawing.
    a, b = (1.6, 14.6), (14.6, 1.6)
    mid = (8.0 + pull * 1.4, 8.0 + pull * 1.4)
    for seg in [(a, mid), (mid, b)]:
        for i in range(40):
            t = i / 39
            x = seg[0][0] + (seg[1][0] - seg[0][0]) * t
            y = seg[0][1] + (seg[1][1] - seg[0][1]) * t
            if s.get(x, y) is None:
                s.set(x, y, c((225, 230, 240)))
    if pull > 0:
        sx, sy = mid
        for i in range(10):
            if s.get(sx - i, sy - i) is None or i > 1:
                s.set(sx - i, sy - i, c((140, 100, 60)))
        for x, y in [(sx - 10, sy - 10), (sx - 9, sy - 10), (sx - 10, sy - 9)]:
            s.set(x, y, c((255, 235, 90)))
        s.set(sx + 1, sy + 1, c((230, 230, 230)))
    s.outline(c((40, 25, 15)))
    save(s.image(), 'item', name + '.png')


# ---------------------------------------------------------------- armor icons
EARTH = {'dark': (60, 42, 22), 'mid': (110, 82, 48), 'light': (150, 116, 70), 'moss': (90, 150, 55), 'moss_light': (140, 200, 90)}

MASKS = {
    'earth_helmet': [
        "................",
        "................",
        "....########....",
        "...##########...",
        "..############..",
        "..############..",
        "..###......###..",
        "..###......###..",
        "..##........##..",
        "................",
    ],
    'earth_chestplate': [
        "..####....####..",
        ".#####....#####.",
        ".##############.",
        ".##############.",
        ".###.######.###.",
        "....########....",
        "....########....",
        "....########....",
        "....########....",
        "....########....",
        "....########....",
        "....########....",
    ],
    'earth_leggings': [
        "...##########...",
        "...##########...",
        "...##########...",
        "...####..####...",
        "...####..####...",
        "...####..####...",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "...###....###...",
    ],
    'earth_boots': [
        "................",
        "................",
        "................",
        "................",
        "................",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "..####....####..",
        ".#####....#####.",
        ".#####....#####.",
    ],
}
MOSS_SPOTS = {
    'earth_helmet': [(4, 3), (5, 3), (9, 4), (10, 3), (3, 5)],
    'earth_chestplate': [(6, 6), (7, 6), (8, 6), (7, 5), (7, 7), (2, 1), (13, 2), (9, 9)],
    'earth_leggings': [(5, 1), (6, 1), (10, 2), (4, 5), (11, 7)],
    'earth_boots': [(4, 7), (11, 6), (2, 9), (13, 9)],
}


def armor_icon(name):
    mask = MASKS[name]
    top = (16 - len(mask)) // 2 + 1
    s = Sprite()
    for y, row in enumerate(mask):
        for x, ch in enumerate(row):
            if ch != '#':
                continue
            yy = y + top
            left = x == 0 or row[x - 1] != '#'
            up = y == 0 or mask[y - 1][x] != '#'
            right = x == 15 or row[x + 1] != '#'
            down = y == len(mask) - 1 or mask[y + 1][x] != '#'
            col = EARTH['light'] if left or up else EARTH['dark'] if right or down else EARTH['mid']
            s.set(x, yy, c(col))
    for x, y in MOSS_SPOTS[name]:
        if s.get(x, y + top) is not None:
            s.set(x, y + top, c(EARTH['moss_light'] if (x + y) % 2 else EARTH['moss']))
    s.outline(c((30, 20, 10)))
    save(s.image(), 'item', name + '.png')


# ---------------------------------------------------------------- worn armor (vanilla humanoid armor layout, 64x32)
def box_faces(u, v, w, h, d):
    """Texture rectangles of a model box: name -> (x0, y0, x1, y1)."""
    return {
        'top': (u + d, v, u + d + w, v + d),
        'bottom': (u + d + w, v, u + d + 2 * w, v + d),
        'right': (u, v + d, u + d, v + d + h),
        'front': (u + d, v + d, u + d + w, v + d + h),
        'left': (u + d + w, v + d, u + 2 * d + w, v + d + h),
        'back': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
    }


def paint_box(img, u, v, w, h, d, rows=None, front_detail=None):
    """Shaded stone-and-moss plating on every face of a box; rows limits which body rows get painted."""
    for name, (x0, y0, x1, y1) in box_faces(u, v, w, h, d).items():
        for y in range(y0, y1):
            row = y - y0 if name not in ('top', 'bottom') else 0
            if rows is not None and name not in ('top', 'bottom') and not rows[0] <= row < rows[1]:
                continue
            if rows is not None and name == 'top' and rows[0] > 0:
                continue
            if rows is not None and name == 'bottom' and rows[1] < h:
                continue
            for x in range(x0, x1):
                edge = x in (x0, x1 - 1) or y in (y0, y1 - 1) or (rows is not None and name not in ('top', 'bottom') and row in (rows[0], rows[1] - 1))
                plate = ((x - x0) // 3 + (y - y0) // 3) % 2
                col = EARTH['dark'] if edge else EARTH['mid'] if plate else EARTH['light']
                if not edge and (x * 7 + y * 13) % 11 == 0:
                    col = EARTH['moss'] if (x + y) % 2 else EARTH['moss_light']
                img.putpixel((x, y), c(col))
        if name == 'front' and front_detail:
            front_detail(img, x0, y0, x1, y1)


def visor(img, x0, y0, x1, y1):
    for x in range(x0 + 1, x1 - 1):
        img.putpixel((x, y0 + 4), c((25, 18, 10)))
    img.putpixel(((x0 + x1) // 2, y0 + 2), c(EARTH['moss_light']))


def emblem(img, x0, y0, x1, y1):
    cx = (x0 + x1) // 2
    for x, y in [(cx - 1, y0 + 3), (cx, y0 + 3), (cx - 1, y0 + 4), (cx, y0 + 4), (cx - 2, y0 + 4), (cx + 1, y0 + 4), (cx - 1, y0 + 5), (cx, y0 + 5)]:
        img.putpixel((x, y), c(EARTH['moss_light']))
    for x, y in [(cx - 1, y0 + 6), (cx, y0 + 6)]:
        img.putpixel((x, y), c((60, 110, 40)))


def worn_armor():
    layer1 = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    paint_box(layer1, 0, 0, 8, 8, 8, front_detail=visor)          # helmet
    paint_box(layer1, 16, 16, 8, 12, 4, front_detail=emblem)      # chestplate body
    paint_box(layer1, 40, 16, 4, 12, 4, rows=(0, 9))              # chestplate arms (upper part)
    paint_box(layer1, 0, 16, 4, 12, 4, rows=(8, 12))              # boots
    save(layer1, 'entity', 'equipment', 'humanoid', 'earth.png')

    layer2 = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    paint_box(layer2, 16, 16, 8, 12, 4, rows=(7, 12))             # leggings belt
    paint_box(layer2, 0, 16, 4, 12, 4, rows=(0, 9))               # leggings legs
    save(layer2, 'entity', 'equipment', 'humanoid_leggings', 'earth.png')


if __name__ == '__main__':
    fire_sword()
    wind_mace()
    water_trident()
    lightning_bow('lightning_bow', 0)
    for i in range(3):
        lightning_bow(f'lightning_bow_pulling_{i}', i + 1)
    for name in MASKS:
        armor_icon(name)
    worn_armor()
    print('gear textures done')
