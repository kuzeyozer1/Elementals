#!/usr/bin/env python3
"""Generates five element-themed PvP arenas as Litematica schematics (arenas/*.litematic) plus top-down previews.

Vanilla blocks only, saved with the Minecraft 1.21.1 data version so Litematica loads them on 1.21.1 and newer.
Usage: gen_arenas.py [output dir]   (default: arenas/ in the repository)
"""
import gzip
import io
import math
import sys
import time
from pathlib import Path

import nbtlib
from nbtlib import Compound, Int, List, Long, LongArray, String
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "arenas"
DATA_VERSION = 3955  # Minecraft 1.21.1

R = 32          # radius of the fighting floor
SIZE = 2 * (R + 7) + 1
C = SIZE // 2   # center
HEIGHT = 40
WALL_TOP = 12


def hash01(x, z, salt):
    h = (x * 73856093) ^ (z * 19349663) ^ (salt * 83492791)
    h = (h ^ (h >> 13)) * 0x5BD1E995 & 0xFFFFFFFF
    return ((h ^ (h >> 15)) & 0xFFFF) / 65535


class Arena:
    def __init__(self, name, description):
        self.name = name
        self.description = description
        self.blocks = {}

    def set(self, x, y, z, block):
        if 0 <= x < SIZE and 0 <= y < HEIGHT and 0 <= z < SIZE:
            self.blocks[(x, y, z)] = block

    def get(self, x, y, z):
        return self.blocks.get((x, y, z), "minecraft:air")

    def disc(self, y, radius, block):
        for x in range(SIZE):
            for z in range(SIZE):
                if dist(x, z) <= radius + 0.5:
                    self.set(x, y, z, block(x, z) if callable(block) else block)

    def ring(self, y, inner, outer, block):
        for x in range(SIZE):
            for z in range(SIZE):
                if inner - 0.5 < dist(x, z) <= outer + 0.5:
                    self.set(x, y, z, block(x, z) if callable(block) else block)

    def column(self, x, z, y1, y2, block):
        for y in range(y1, y2 + 1):
            self.set(x, y, z, block)

    def box(self, x1, y1, z1, x2, y2, z2, block):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.set(x, y, z, block)


def dist(x, z):
    return math.hypot(x - C, z - C)


def angle(x, z):
    return math.atan2(z - C, x - C)


def pillar_spots(radius, count=8, offset=0.0):
    spots = []
    for k in range(count):
        a = offset + k * 2 * math.pi / count
        spots.append((round(C + radius * math.cos(a)), round(C + radius * math.sin(a))))
    return spots


def spawn_pads(arena, block, marker):
    """Two 3x3 spawn pads facing each other near the north and south walls, with a marker in the middle."""
    for sz in (C - R + 4, C + R - 4):
        arena.box(C - 1, 1, sz - 1, C + 1, 1, sz + 1, block)
        arena.set(C, 1, sz, marker)


def segment(x, z, count):
    """Which of `count` equal angular segments around the center (x, z) is in."""
    return int((angle(x, z) + math.pi) / (2 * math.pi) * count) % count


def shell(arena, base, wall, trim, window, tower, tower_top):
    """Foundation, a 3 thick wall with two rows of windows, a walkway with battlements, eight towers and two gates."""
    arena.disc(0, R + 6, base)
    for y in range(1, WALL_TOP):
        windows = y in (4, 5, 8, 9)
        arena.ring(y, R + 1, R + 3, lambda x, z, windows=windows: window if windows and segment(x, z, 64) % 4 == 1 else wall)
    arena.ring(WALL_TOP, R + 1, R + 3, trim)
    arena.ring(WALL_TOP + 1, R + 3, R + 3, lambda x, z: trim if segment(x, z, 96) % 2 == 0 else "minecraft:air")
    # Towers: 5x5, four blocks above the walkway, with battlements.
    for tx, tz in pillar_spots(R + 2, 8, math.pi / 8):
        arena.box(tx - 2, 1, tz - 2, tx + 2, WALL_TOP + 4, tz + 2, tower)
        arena.box(tx - 1, WALL_TOP + 1, tz - 1, tx + 1, WALL_TOP + 4, tz + 1, "minecraft:air")
        arena.box(tx - 1, WALL_TOP + 1, tz - 1, tx + 1, WALL_TOP + 1, tz + 1, trim)
        for dx, dz in ((-2, -2), (2, -2), (-2, 2), (2, 2), (0, -2), (0, 2), (-2, 0), (2, 0)):
            arena.set(tx + dx, WALL_TOP + 5, tz + dz, trim)
        arena.set(tx, WALL_TOP + 2, tz, tower_top)
    # Gates, 5 wide and 5 tall, on the east and west sides.
    for gx in list(range(C - R - 3, C - R)) + list(range(C + R + 1, C + R + 4)):
        arena.box(gx, 1, C - 2, gx, 5, C + 2, "minecraft:air")


def blob(arena, cx, cy, cz, rx, ry, rz, block, only_air=False):
    """An ellipsoid of blocks; `block` may be a function of (x, y, z)."""
    for x in range(int(cx - rx), int(cx + rx) + 1):
        for y in range(int(cy - ry), int(cy + ry) + 1):
            for z in range(int(cz - rz), int(cz + rz) + 1):
                if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2 <= 1.0:
                    if only_air and arena.get(x, y, z) != "minecraft:air":
                        continue
                    arena.set(x, y, z, block(x, y, z) if callable(block) else block)


# ---------------------------------------------------------------- the five arenas

def fire():
    a = Arena("Fire Arena", "Elementals Fire Arena: a volcano with a lava crater and smoke, blackstone and nether brick walls, a lava moat outside.")
    shell(a, "minecraft:blackstone", "minecraft:nether_bricks", "minecraft:red_nether_bricks", "minecraft:red_stained_glass",
          "minecraft:polished_blackstone_bricks", "minecraft:shroomlight")
    def floor(x, z):
        d = dist(x, z)
        if abs(d - 14) < 0.5 or abs(d - 24) < 0.5:
            return "minecraft:red_nether_bricks"
        if hash01(x, z, 1) < 0.03:
            return "minecraft:shroomlight"
        return "minecraft:polished_blackstone_bricks" if hash01(x, z, 2) < 0.8 else "minecraft:cracked_polished_blackstone_bricks"
    a.disc(1, R, floor)
    # Lava moat outside the wall, held in by a blackstone rim, with bridges at the gates.
    a.ring(1, R + 4, R + 5, "minecraft:lava")
    a.ring(1, R + 6, R + 6, "minecraft:polished_blackstone")
    a.ring(2, R + 6, R + 6, "minecraft:polished_blackstone_wall")
    for gx in list(range(C - R - 6, C - R - 3)) + list(range(C + R + 4, C + R + 7)):
        a.box(gx, 1, C - 2, gx, 1, C + 2, "minecraft:polished_blackstone_bricks")
        a.box(gx, 2, C - 2, gx, 5, C + 2, "minecraft:air")
    # The volcano: a basalt and blackstone cone, a lava crater on top, smoke from signal fires.
    peak = 17
    for x in range(C - 12, C + 13):
        for z in range(C - 12, C + 13):
            d = dist(x, z)
            if d > 11.5:
                continue
            top = peak if d < 4.5 else 1 + round((peak - 1) * (1 - ((d - 4.5) / 7) ** 1.2))
            for y in range(1, top + 1):
                n = hash01(x * 7 + y, z, 11)
                block = "minecraft:basalt[axis=y]" if n < 0.45 else "minecraft:blackstone" if n < 0.85 else "minecraft:red_nether_bricks"
                if y == top and hash01(x, z, 12) < 0.15:
                    block = "minecraft:shroomlight"
                a.set(x, y, z, block)
            if d < 3.2:
                for y in range(peak - 2, peak + 1):
                    a.set(x, y, z, "minecraft:air")
                a.set(x, peak - 3, z, "minecraft:magma_block")
                a.set(x, peak - 2, z, "minecraft:lava")
    for dx, dz in ((4, 0), (-4, 0)):
        a.set(C + dx, peak, C + dz, "minecraft:hay_block[axis=y]")
        a.set(C + dx, peak + 1, C + dz, "minecraft:campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
    # Cover: basalt columns.
    for k, (x, z) in enumerate(pillar_spots(20, 6, 0.4)):
        a.box(x, 2, z, x + 1, 3 + k % 2, z + 1, "minecraft:basalt[axis=y]")
        a.set(x, 4 + k % 2, z, "minecraft:lantern[hanging=false,waterlogged=false]")
    spawn_pads(a, "minecraft:red_nether_bricks", "minecraft:shroomlight")
    return a


def wind():
    a = Arena("Wind Arena", "Elementals Wind Arena: a glass and cloud tornado in the middle, cloud platforms to launch from, quartz and glass walls.")
    shell(a, "minecraft:calcite", "minecraft:white_stained_glass", "minecraft:quartz_bricks", "minecraft:light_blue_stained_glass",
          "minecraft:quartz_block", "minecraft:sea_lantern")
    def floor(x, z):
        d = dist(x, z)
        swirl = (angle(x, z) * 2 / math.pi + d / 9) % 1
        if swirl < 0.2:
            return "minecraft:light_blue_concrete"
        if swirl < 0.27:
            return "minecraft:white_concrete"
        return "minecraft:smooth_quartz" if hash01(x, z, 3) < 0.85 else "minecraft:calcite"
    a.disc(1, R, floor)
    # The tornado: three spiralling bands of cloud and glass, widening as they rise, on a calcite mound.
    blob(a, C, 1, C, 6, 2, 6, "minecraft:calcite")
    for y in range(2, 34):
        radius = 2.2 + y * 0.24
        for arm in range(3):
            base_angle = y * 0.32 + arm * 2 * math.pi / 3
            for step in range(-6, 7):
                t = base_angle + step * 0.06
                for thickness in (0, 0.9):
                    x = round(C + (radius + thickness) * math.cos(t))
                    z = round(C + (radius + thickness) * math.sin(t))
                    n = hash01(x, z, y)
                    block = "minecraft:white_wool" if n < 0.45 else "minecraft:white_stained_glass" if n < 0.8 else "minecraft:light_blue_stained_glass"
                    a.set(x, y, z, block)
    a.column(C, C, 2, 6, "minecraft:quartz_pillar[axis=y]")
    a.set(C, 7, C, "minecraft:end_rod[facing=up]")
    # Cloud platforms around the tornado to launch from.
    for k, (x, z) in enumerate(pillar_spots(20, 6, math.pi / 6)):
        y = 10 + (k % 3) * 3
        blob(a, x, y, z, 3.2, 1.2, 3.2, "minecraft:white_wool")
        a.set(x, y - 1, z, "minecraft:sea_lantern")
    spawn_pads(a, "minecraft:light_blue_concrete", "minecraft:sea_lantern")
    return a


def water():
    a = Arena("Water Arena", "Elementals Water Arena: a three-tier fountain in the middle, water channels to the walls, coral, prismarine walls.")
    shell(a, "minecraft:prismarine", "minecraft:dark_prismarine", "minecraft:prismarine_bricks", "minecraft:blue_stained_glass",
          "minecraft:prismarine_bricks", "minecraft:sea_lantern")
    def floor(x, z):
        d = dist(x, z)
        if (abs(x - C) <= 1 or abs(z - C) <= 1) and 11 < d < R - 5:
            return "minecraft:water[level=0]"
        if abs(d - 20) < 0.5:
            return "minecraft:dark_prismarine"
        if hash01(x, z, 4) < 0.04:
            return "minecraft:sea_lantern"
        return "minecraft:prismarine_bricks" if hash01(x, z, 5) < 0.7 else "minecraft:prismarine"
    a.disc(1, R, floor)
    # The fountain: three bowls on a central column, with water spilling from the top into each one.
    def bowl(y, radius, rim):
        for x in range(C - radius - 1, C + radius + 2):
            for z in range(C - radius - 1, C + radius + 2):
                d = dist(x, z)
                if d <= radius + 0.5:
                    a.set(x, y, z, "minecraft:prismarine_bricks")
                    if d > radius - 0.5:
                        for yy in range(y + 1, y + rim + 1):
                            a.set(x, yy, z, "minecraft:dark_prismarine")
                    else:
                        for yy in range(y + 1, y + rim + 1):
                            a.set(x, yy, z, "minecraft:water[level=0]")
    bowl(1, 10, 2)
    a.box(C - 1, 2, C - 1, C + 1, 8, C + 1, "minecraft:prismarine_bricks")
    bowl(8, 6, 1)
    a.box(C - 1, 9, C - 1, C + 1, 14, C + 1, "minecraft:prismarine_bricks")
    bowl(14, 3, 1)
    a.column(C, C, 15, 19, "minecraft:prismarine_bricks")
    a.set(C, 20, C, "minecraft:sea_lantern")
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        a.set(C + dx, 20, C + dz, "minecraft:water[level=0]")
    for x, z in pillar_spots(7.8, 8, math.pi / 8):
        a.set(x, 4, z, "minecraft:sea_lantern")
    # Coral reefs beside the channels (coral stays alive while it touches water).
    corals = ["tube", "brain", "bubble", "fire", "horn"]
    for k, (x, z) in enumerate(pillar_spots(17, 4, math.pi / 4)):
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                a.set(x + dx, 1, z + dz, "minecraft:water[level=0]")
        a.set(x, 2, z, f"minecraft:{corals[k % 5]}_coral_block")
        a.set(x, 1, z, f"minecraft:{corals[(k + 2) % 5]}_coral_block")
    spawn_pads(a, "minecraft:dark_prismarine", "minecraft:sea_lantern")
    return a


def lightning():
    a = Arena("Lightning Arena", "Elementals Lightning Arena: a copper tesla tower struck by a giant lightning bolt, deepslate and waxed copper.")
    shell(a, "minecraft:deepslate_tiles", "minecraft:tuff_bricks", "minecraft:waxed_oxidized_cut_copper", "minecraft:gray_stained_glass",
          "minecraft:polished_tuff", "minecraft:waxed_copper_bulb[lit=true,powered=false]")
    def floor(x, z):
        d = dist(x, z)
        ring = int(d) % 7
        if ring == 0 and d > 8:
            return "minecraft:waxed_cut_copper"
        if ring == 3 and d > 8:
            return "minecraft:waxed_weathered_cut_copper"
        if hash01(x, z, 6) < 0.03:
            return "minecraft:waxed_copper_bulb[lit=true,powered=false]"
        return "minecraft:polished_deepslate" if hash01(x, z, 7) < 0.6 else "minecraft:deepslate_bricks"
    a.disc(1, R, floor)
    # The tesla tower: a copper column with glowing coils, a copper sphere and a lightning rod on top.
    a.box(C - 3, 1, C - 3, C + 3, 2, C + 3, "minecraft:polished_deepslate")
    a.box(C - 2, 3, C - 2, C + 2, 3, C + 2, "minecraft:waxed_oxidized_cut_copper")
    for y in range(4, 21):
        block = "minecraft:waxed_copper_grate" if y % 4 == 2 else "minecraft:waxed_cut_copper"
        a.box(C - 1, y, C - 1, C + 1, y, C + 1, block)
        if y % 4 == 0:
            for x, z in pillar_spots(2.6, 12):
                a.set(x, y, z, "minecraft:waxed_copper_bulb[lit=true,powered=false]")
    blob(a, C, 23, C, 3.3, 3.3, 3.3, lambda x, y, z: "minecraft:waxed_copper_block" if hash01(x, z, y) < 0.7 else "minecraft:waxed_exposed_copper")
    a.column(C, C, 27, 28, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    # A giant lightning bolt striking the tower from above.
    bolt = [(-1, 39), (5, 35), (1, 34), (7, 30), (3, 29), (4, 28)]
    for (x1, y1), (x2, y2) in zip(bolt, bolt[1:]):
        steps = max(abs(x2 - x1), abs(y2 - y1)) * 3
        for i in range(steps + 1):
            t = i / steps
            x = round(C - 4 + x1 + (x2 - x1) * t)
            y = round(y1 + (y2 - y1) * t)
            for dz in (-1, 0, 1):
                a.set(x, y, C + dz, "minecraft:yellow_concrete")
                a.set(x + 1, y, C + dz, "minecraft:ochre_froglight" if dz == 0 else "minecraft:yellow_concrete")
    # Cover: copper conductors with lightning rods.
    for x, z in pillar_spots(19, 6):
        a.box(x, 2, z, x + 1, 3, z + 1, "minecraft:waxed_chiseled_copper")
        a.set(x, 4, z, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    spawn_pads(a, "minecraft:waxed_oxidized_cut_copper", "minecraft:waxed_copper_bulb[lit=true,powered=false]")
    return a


def earth():
    a = Arena("Earth Arena", "Elementals Earth Arena: a giant tree with roots and an azalea canopy, boulders for cover, mossy stone and mud.")
    shell(a, "minecraft:stone", "minecraft:mud_bricks", "minecraft:mossy_stone_bricks", "minecraft:green_stained_glass",
          "minecraft:mossy_stone_bricks", "minecraft:verdant_froglight")
    def floor(x, z):
        n = hash01(x // 2, z // 2, 8)
        if hash01(x, z, 9) < 0.03:
            return "minecraft:ochre_froglight"
        if n < 0.3:
            return "minecraft:moss_block"
        if n < 0.55:
            return "minecraft:mossy_stone_bricks"
        if n < 0.75:
            return "minecraft:packed_mud"
        if n < 0.9:
            return "minecraft:stone_bricks"
        return "minecraft:coarse_dirt"
    a.disc(1, R, floor)
    log = "minecraft:jungle_log[axis=y]"
    leaves = "minecraft:azalea_leaves[distance=1,persistent=true,waterlogged=false]"
    flowering = "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]"
    # The giant tree: a mossy mound, a wide trunk, roots, branches and a big azalea canopy.
    blob(a, C, 1, C, 8, 2.5, 8, lambda x, y, z: "minecraft:moss_block" if y >= 2 else "minecraft:rooted_dirt")
    for x in range(C - 2, C + 3):
        for z in range(C - 2, C + 3):
            if dist(x, z) <= 2.3:
                a.column(x, z, 2, 22, log)
    for k in range(8):
        t = k * math.pi / 4 + 0.2
        for r in range(2, 9):
            x, z = round(C + r * math.cos(t)), round(C + r * math.sin(t))
            axis = "x" if abs(math.cos(t)) > abs(math.sin(t)) else "z"
            a.set(x, 2 if r < 6 else 1, z, f"minecraft:jungle_log[axis={axis}]")
    for k in range(4):
        t = k * math.pi / 2 + math.pi / 4
        for r in range(2, 8):
            x, z = round(C + r * math.cos(t)), round(C + r * math.sin(t))
            axis = "x" if abs(math.cos(t)) > abs(math.sin(t)) else "z"
            a.set(x, 16 + r // 2, z, f"minecraft:jungle_log[axis={axis}]")
    blob(a, C, 24, C, 11, 6, 11, lambda x, y, z: "minecraft:shroomlight" if hash01(x, z, y) < 0.03 else flowering if hash01(x, y, z) < 0.35 else leaves, only_air=True)
    blob(a, C, 30, C, 6, 3, 6, lambda x, y, z: flowering if hash01(x, y, z) < 0.35 else leaves, only_air=True)
    # Boulders for cover.
    for k, (x, z) in enumerate(pillar_spots(20, 6, 0.3)):
        blob(a, x, 2, z, 2.4, 2.2, 2.4, lambda bx, by, bz, k=k: "minecraft:mossy_cobblestone" if hash01(bx, by, bz + k) < 0.5 else "minecraft:andesite")
        a.set(x, 1, z, "minecraft:andesite")
        a.set(x, 5, z, "minecraft:moss_carpet")
    spawn_pads(a, "minecraft:mossy_stone_bricks", "minecraft:verdant_froglight")
    return a


# ---------------------------------------------------------------- Litematica format

def parse_state(state):
    if "[" not in state:
        return state, {}
    name, props = state[:-1].split("[", 1)
    return name, dict(p.split("=") for p in props.split(","))


def pack(indices, bits):
    """Litematica's bit array: values packed tightly, a value may span two longs."""
    total_bits = len(indices) * bits
    longs = [0] * ((total_bits + 63) // 64)
    for i, value in enumerate(indices):
        start = i * bits
        li, off = divmod(start, 64)
        longs[li] |= (value << off) & 0xFFFFFFFFFFFFFFFF
        if off + bits > 64:
            longs[li + 1] |= value >> (64 - off)
    return [v - (1 << 64) if v >= (1 << 63) else v for v in longs]


def save(arena, path):
    palette = ["minecraft:air"]
    index_of = {"minecraft:air": 0}
    indices = []
    for y in range(HEIGHT):
        for z in range(SIZE):
            for x in range(SIZE):
                state = arena.get(x, y, z)
                if state not in index_of:
                    index_of[state] = len(palette)
                    palette.append(state)
                indices.append(index_of[state])
    bits = max(2, math.ceil(math.log2(len(palette))))
    palette_nbt = List[Compound]()
    for state in palette:
        name, props = parse_state(state)
        entry = Compound({"Name": String(name)})
        if props:
            entry["Properties"] = Compound({k: String(v) for k, v in props.items()})
        palette_nbt.append(entry)
    now = int(time.time() * 1000)
    blocks = sum(1 for v in indices if v)
    size = Compound({"x": Int(SIZE), "y": Int(HEIGHT), "z": Int(SIZE)})
    root = Compound({
        "MinecraftDataVersion": Int(DATA_VERSION),
        "Version": Int(7),
        "SubVersion": Int(1),
        "Metadata": Compound({
            "Name": String(arena.name),
            "Author": String("Elementals"),
            "Description": String(arena.description),
            "RegionCount": Int(1),
            "TotalVolume": Int(SIZE * SIZE * HEIGHT),
            "TotalBlocks": Int(blocks),
            "TimeCreated": Long(now),
            "TimeModified": Long(now),
            "EnclosingSize": size,
        }),
        "Regions": Compound({
            arena.name: Compound({
                "Position": Compound({"x": Int(0), "y": Int(0), "z": Int(0)}),
                "Size": size,
                "BlockStatePalette": palette_nbt,
                "BlockStates": LongArray(pack(indices, bits)),
                "TileEntities": List[Compound](),
                "Entities": List[Compound](),
                "PendingBlockTicks": List[Compound](),
                "PendingFluidTicks": List[Compound](),
            })
        }),
    })
    buf = io.BytesIO()
    nbtlib.File(root).write(buf)
    path.write_bytes(gzip.compress(buf.getvalue()))
    return len(palette), blocks


# ---------------------------------------------------------------- previews

COLORS = {
    "air": None, "red_stained_glass": (200, 50, 40), "white_stained_glass": (225, 235, 240), "light_blue_stained_glass": (140, 200, 240),
    "gray_stained_glass": (90, 95, 100), "lava": (230, 90, 20), "water": (50, 100, 220), "fire": (255, 140, 30),
    "shroomlight": (255, 170, 80), "sea_lantern": (200, 235, 230), "froglight": (220, 230, 140), "copper_bulb": (240, 190, 110),
    "red_nether": (110, 20, 25), "nether_bricks": (60, 25, 30), "blackstone": (45, 40, 50), "basalt": (80, 80, 85), "netherrack": (110, 50, 50),
    "magma": (180, 70, 20), "light_blue": (90, 180, 230), "white": (235, 235, 235), "quartz": (232, 228, 220), "calcite": (225, 225, 222),
    "end_rod": (250, 250, 240), "dark_prismarine": (50, 90, 80), "prismarine": (100, 170, 155), "coral": (200, 90, 160), "blue_stained": (60, 80, 200),
    "yellow": (240, 200, 40), "oxidized": (80, 160, 130), "weathered": (110, 150, 110), "copper": (190, 110, 80), "tuff": (100, 100, 95),
    "deepslate": (70, 70, 75), "lightning_rod": (200, 120, 90), "gray_stained": (100, 100, 100), "moss": (90, 120, 50), "mud": (130, 100, 80),
    "mossy": (100, 120, 90), "stone_bricks": (125, 125, 125), "coarse": (120, 90, 60), "azalea": (100, 140, 50), "jungle_log": (90, 70, 40),
    "andesite": (135, 135, 135), "cobblestone": (110, 110, 110), "green_stained": (80, 150, 60), "stone": (120, 120, 120), "polished": (60, 60, 65),
    "lantern": (230, 180, 90), "wool": (245, 245, 245), "hay": (200, 170, 40), "campfire": (255, 120, 30), "grate": (180, 110, 80),
    "rooted_dirt": (130, 95, 70), "leaves": (90, 140, 60), "log": (90, 70, 40),
}


def color_of(state):
    name = state.split("[")[0].replace("minecraft:", "")
    for key, color in COLORS.items():
        if key in name:
            return color
    return (150, 150, 150)


def preview(arena, path, scale=6):
    img = Image.new("RGB", (SIZE * scale, SIZE * scale), (30, 30, 36))
    for x in range(SIZE):
        for z in range(SIZE):
            for y in range(HEIGHT - 1, -1, -1):
                state = arena.get(x, y, z)
                if state != "minecraft:air":
                    r, g, b = color_of(state)
                    shade = 0.75 + 0.25 * y / HEIGHT
                    img.paste((int(r * shade), int(g * shade), int(b * shade)), (x * scale, z * scale, (x + 1) * scale, (z + 1) * scale))
                    break
    img.save(path)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for build in (fire, wind, water, lightning, earth):
        arena = build()
        file_name = arena.name.lower().replace(" ", "_")
        palette, blocks = save(arena, OUT / f"{file_name}.litematic")
        preview(arena, OUT / f"{file_name}.png")
        print(f"{arena.name}: {SIZE}x{HEIGHT}x{SIZE}, {blocks} blocks, {palette} block types")


if __name__ == "__main__":
    main()
