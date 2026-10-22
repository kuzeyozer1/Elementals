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

R = 22          # radius of the fighting floor
SIZE = 2 * (R + 6) + 1
C = SIZE // 2   # center
HEIGHT = 16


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
    """Two 3x3 spawn pads facing each other, with a marker in the middle."""
    for sz in (C - R + 3, C + R - 3):
        arena.box(C - 1, 1, sz - 1, C + 1, 1, sz + 1, block)
        arena.set(C, 1, sz, marker)


def shell(arena, base, wall, trim, window, wall_top=6):
    """Foundation, wall ring with windows and a trim band; arena-specific floors go on y=1."""
    arena.disc(0, R + 5, base)
    for y in range(1, wall_top + 1):
        arena.ring(y, R + 1, R + 2, lambda x, z, y=y: window if 3 <= y <= 4 and int((angle(x, z) + math.pi) / (2 * math.pi) * 48) % 4 == 1 else wall)
    arena.ring(wall_top + 1, R + 1, R + 2, trim)
    # Two gates, opposite each other, on the east and west sides.
    for gx in (C - R - 2, C - R - 1, C + R + 1, C + R + 2):
        arena.box(gx, 1, C - 1, gx, 3, C + 1, "minecraft:air")


# ---------------------------------------------------------------- the five arenas

def fire():
    a = Arena("Fire Arena", "Elementals Fire Arena: blackstone and nether brick, a lava moat behind the walls, shroomlight lights.")
    shell(a, "minecraft:blackstone", "minecraft:nether_bricks", "minecraft:red_nether_bricks", "minecraft:red_stained_glass")
    # Floor: blackstone bricks with red nether brick rings and an ember emblem in the middle.
    def floor(x, z):
        d = dist(x, z)
        if d < 3.5:
            return "minecraft:shroomlight" if d < 1 else "minecraft:red_nether_bricks"
        if abs(d - 9) < 0.5 or abs(d - 16) < 0.5:
            return "minecraft:red_nether_bricks"
        if hash01(x, z, 1) < 0.04:
            return "minecraft:shroomlight"
        return "minecraft:polished_blackstone_bricks" if hash01(x, z, 2) < 0.8 else "minecraft:cracked_polished_blackstone_bricks"
    a.disc(1, R, floor)
    # Lava moat outside the wall, held in by a blackstone rim.
    a.ring(1, R + 3, R + 4, "minecraft:lava")
    a.ring(1, R + 5, R + 5, "minecraft:polished_blackstone")
    a.ring(2, R + 5, R + 5, "minecraft:polished_blackstone_wall")
    # Bridges over the moat at the gates.
    for gx in list(range(C - R - 5, C - R - 2)) + list(range(C + R + 3, C + R + 6)):
        a.box(gx, 1, C - 1, gx, 1, C + 1, "minecraft:polished_blackstone_bricks")
        a.box(gx, 2, C - 1, gx, 3, C + 1, "minecraft:air")
    # Basalt pillars with fire on top (on netherrack, so it burns forever).
    for x, z in pillar_spots(R + 1.5, 8, math.pi / 8):
        a.column(x, z, 1, 9, "minecraft:basalt[axis=y]")
        a.set(x, 10, z, "minecraft:netherrack")
        a.set(x, 11, z, "minecraft:fire[age=0,east=false,north=false,south=false,up=false,west=false]")
    # Cover: four low blackstone walls around the middle.
    for dx, dz in ((0, -11), (0, 11), (-11, 0), (11, 0)):
        horizontal = dz != 0
        for i in range(-2, 3):
            x, z = (C + dx + i, C + dz) if horizontal else (C + dx, C + dz + i)
            a.column(x, z, 2, 3 if abs(i) < 2 else 2, "minecraft:polished_blackstone_bricks")
        a.set(C + dx, 4, C + dz, "minecraft:lantern[hanging=false,waterlogged=false]")
    spawn_pads(a, "minecraft:red_nether_bricks", "minecraft:magma_block")
    return a


def wind():
    a = Arena("Wind Arena", "Elementals Wind Arena: quartz and calcite swirl, glass walls, cloud platforms to launch from with the Wind Mace.")
    shell(a, "minecraft:calcite", "minecraft:white_stained_glass", "minecraft:quartz_bricks", "minecraft:light_blue_stained_glass", wall_top=4)
    # Floor: a four-armed swirl of light blue on white.
    def floor(x, z):
        d = dist(x, z)
        if d < 2:
            return "minecraft:sea_lantern"
        swirl = (angle(x, z) * 2 / math.pi + d / 7) % 1
        if swirl < 0.22:
            return "minecraft:light_blue_concrete"
        if swirl < 0.3:
            return "minecraft:white_concrete"
        return "minecraft:smooth_quartz" if hash01(x, z, 3) < 0.85 else "minecraft:calcite"
    a.disc(1, R, floor)
    # Quartz pillars with end rods.
    for x, z in pillar_spots(R + 1.5, 8):
        a.column(x, z, 1, 9, "minecraft:quartz_pillar[axis=y]")
        a.set(x, 10, z, "minecraft:end_rod[facing=up]")
    # Cloud platforms high above the floor: jump points for mace smashes.
    for k, (x, z) in enumerate(pillar_spots(12, 4, math.pi / 4)):
        y = 9 + (k % 2) * 2
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if abs(dx) + abs(dz) <= 3:
                    a.set(x + dx, y, z + dz, "minecraft:white_wool")
        a.set(x, y - 1, z, "minecraft:sea_lantern")
    spawn_pads(a, "minecraft:light_blue_concrete", "minecraft:sea_lantern")
    return a


def water():
    a = Arena("Water Arena", "Elementals Water Arena: prismarine, sea lanterns and shallow water channels crossing the floor.")
    shell(a, "minecraft:prismarine", "minecraft:dark_prismarine", "minecraft:prismarine_bricks", "minecraft:blue_stained_glass")
    def floor(x, z):
        d = dist(x, z)
        if d < 2.5:
            return "minecraft:sea_lantern"
        if (abs(x - C) <= 1 or abs(z - C) <= 1) and 5 < d < R - 4:
            return "minecraft:water[level=0]"
        if abs(d - 12) < 0.5:
            return "minecraft:dark_prismarine"
        if hash01(x, z, 4) < 0.05:
            return "minecraft:sea_lantern"
        return "minecraft:prismarine_bricks" if hash01(x, z, 5) < 0.7 else "minecraft:prismarine"
    a.disc(1, R, floor)
    # Coral beside the channels (it stays alive while it touches water).
    for (x, z), coral in zip(pillar_spots(9, 8, math.pi / 8), ["tube", "brain", "bubble", "fire", "horn", "tube", "brain", "bubble"]):
        sx = x + (2 if x > C else -2 if x < C else 0)
        sz = z + (2 if z > C else -2 if z < C else 0)
        a.set(sx, 2, sz, f"minecraft:{coral}_coral_block")
    # Pillars of prismarine with sea lanterns.
    for x, z in pillar_spots(R + 1.5, 8):
        a.column(x, z, 1, 8, "minecraft:dark_prismarine")
        a.set(x, 9, z, "minecraft:sea_lantern")
        a.set(x, 10, z, "minecraft:prismarine_wall")
    # Cover: four rounded prismarine blocks.
    for x, z in pillar_spots(16, 4, math.pi / 4):
        a.box(x - 1, 2, z - 1, x + 1, 2, z + 1, "minecraft:prismarine_bricks")
        a.set(x, 3, z, "minecraft:sea_lantern")
    spawn_pads(a, "minecraft:dark_prismarine", "minecraft:sea_lantern")
    return a


def lightning():
    a = Arena("Lightning Arena", "Elementals Lightning Arena: deepslate and waxed copper, lightning rods on every pillar, a yellow bolt in the middle.")
    shell(a, "minecraft:deepslate_tiles", "minecraft:tuff_bricks", "minecraft:waxed_oxidized_cut_copper", "minecraft:gray_stained_glass")
    art = [
        "......####",
        ".....####.",
        "....####..",
        "...####...",
        "..####....",
        ".#########",
        "#########.",
        "....####..",
        "...####...",
        "..####....",
        ".####.....",
        "###.......",
        "##........",
    ]
    bolt = {(col - 5, row - 6) for row, line in enumerate(art) for col, ch in enumerate(line) if ch == "#"}
    def floor(x, z):
        d = dist(x, z)
        if (x - C, z - C) in bolt:
            return "minecraft:yellow_concrete"
        if d < 8:
            return "minecraft:polished_deepslate"
        ring = int(d) % 6
        if ring == 0:
            return "minecraft:waxed_cut_copper"
        if ring == 3:
            return "minecraft:waxed_weathered_cut_copper"
        if hash01(x, z, 6) < 0.04:
            return "minecraft:waxed_copper_bulb[lit=true,powered=false]"
        return "minecraft:polished_deepslate" if hash01(x, z, 7) < 0.6 else "minecraft:deepslate_bricks"
    a.disc(1, R, floor)
    # Pillars with lightning rods.
    for x, z in pillar_spots(R + 1.5, 8, math.pi / 8):
        a.column(x, z, 1, 9, "minecraft:polished_tuff")
        a.set(x, 10, z, "minecraft:waxed_copper_bulb[lit=true,powered=false]")
        a.set(x, 11, z, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    # Cover: copper conductor blocks.
    for x, z in pillar_spots(13, 6):
        a.column(x, z, 2, 3, "minecraft:waxed_chiseled_copper")
        a.set(x, 4, z, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    spawn_pads(a, "minecraft:waxed_oxidized_cut_copper", "minecraft:waxed_copper_bulb[lit=true,powered=false]")
    return a


def earth():
    a = Arena("Earth Arena", "Elementals Earth Arena: mossy stone, mud and moss, boulders for cover and azalea trees on the pillars.")
    shell(a, "minecraft:stone", "minecraft:mud_bricks", "minecraft:mossy_stone_bricks", "minecraft:green_stained_glass")
    def floor(x, z):
        d = dist(x, z)
        if d < 2:
            return "minecraft:verdant_froglight"
        n = hash01(x // 2, z // 2, 8)
        if hash01(x, z, 9) < 0.035:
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
    leaves = "minecraft:azalea_leaves[distance=1,persistent=true,waterlogged=false]"
    flowering = "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]"
    # Pillars: jungle logs with an azalea canopy.
    for x, z in pillar_spots(R + 1.5, 8):
        a.column(x, z, 1, 9, "minecraft:jungle_log[axis=y]")
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                for dy in (9, 10):
                    if (dx, dz) != (0, 0) or dy == 10:
                        a.set(x + dx, dy, z + dz, flowering if hash01(x + dx, z + dz, dy) < 0.4 else leaves)
    # Boulders for cover.
    for k, (x, z) in enumerate(pillar_spots(12, 5, 0.3)):
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                h = 2 + (1 if abs(dx) + abs(dz) == 0 else 0) + (1 if hash01(x + dx, z + dz, 10) < 0.3 else 0)
                for y in range(2, h + 1):
                    a.set(x + dx, y, z + dz, "minecraft:mossy_cobblestone" if hash01(x + dx, y, z + dz + k) < 0.5 else "minecraft:andesite")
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
    "air": None, "lava": (230, 90, 20), "water": (50, 100, 220), "fire": (255, 140, 30),
    "shroomlight": (255, 170, 80), "sea_lantern": (200, 235, 230), "froglight": (220, 230, 140), "copper_bulb": (240, 190, 110),
    "red_nether": (110, 20, 25), "nether_bricks": (60, 25, 30), "blackstone": (45, 40, 50), "basalt": (80, 80, 85), "netherrack": (110, 50, 50),
    "magma": (180, 70, 20), "light_blue": (90, 180, 230), "white": (235, 235, 235), "quartz": (232, 228, 220), "calcite": (225, 225, 222),
    "end_rod": (250, 250, 240), "dark_prismarine": (50, 90, 80), "prismarine": (100, 170, 155), "coral": (200, 90, 160), "blue_stained": (60, 80, 200),
    "yellow": (240, 200, 40), "oxidized": (80, 160, 130), "weathered": (110, 150, 110), "copper": (190, 110, 80), "tuff": (100, 100, 95),
    "deepslate": (70, 70, 75), "lightning_rod": (200, 120, 90), "gray_stained": (100, 100, 100), "moss": (90, 120, 50), "mud": (130, 100, 80),
    "mossy": (100, 120, 90), "stone_bricks": (125, 125, 125), "coarse": (120, 90, 60), "azalea": (100, 140, 50), "jungle_log": (90, 70, 40),
    "andesite": (135, 135, 135), "cobblestone": (110, 110, 110), "green_stained": (80, 150, 60), "stone": (120, 120, 120), "polished": (60, 60, 65),
    "lantern": (230, 180, 90), "wool": (245, 245, 245),
}


def color_of(state):
    name = state.split("[")[0].replace("minecraft:", "")
    for key, color in COLORS.items():
        if key in name:
            return color
    return (150, 150, 150)


def preview(arena, path, scale=8):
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
