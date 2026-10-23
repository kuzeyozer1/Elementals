#!/usr/bin/env python3
"""Generates the Bedrock add-on JSON and textures in bedrock/Elementals_BP and bedrock/Elementals_RP.

The scripts (bedrock/Elementals_BP/scripts) are written by hand; everything else comes from here.
Textures and names are taken from the Java mod's assets, recipes are converted from its data.

Usage: gen_bedrock.py <bedrock-samples dir>
  The samples dir holds vanilla Bedrock files this copies from:
  bp/entities/*.json, rp/entity/*.entity.json and rp/attachables/*.json (from Mojang's bedrock-samples).
"""
import copy
import json
import re
import shutil
import sys
import uuid
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
JAVA = ROOT / "src/main/resources"
JTEX = JAVA / "assets/elementals/textures"
BP = ROOT / "bedrock/Elementals_BP"
RP = ROOT / "bedrock/Elementals_RP"
SAMPLES = Path(sys.argv[1]) if len(sys.argv) > 1 else None
NS = "elementals"
VERSION = [3, 7, 0]
MIN_ENGINE = [1, 21, 100]
SCRIPT_API = "2.10.0"
SCRIPT_UI_API = "2.0.0"
FORMAT_BLOCK = "1.21.100"
FORMAT_ITEM = "1.21.100"
ELEMENTS = ["fire", "wind", "water", "lightning", "earth"]

LANG = json.loads((JAVA / "assets/elementals/lang/en_us.json").read_text())


def uid(name):
    return str(uuid.uuid5(uuid.UUID("5d0f6a52-6c4e-4b33-9f6c-0e1e1e1a2b3c"), name))


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def sample(rel):
    """Vanilla files may contain comments and trailing commas."""
    text = (SAMPLES / rel).read_text()
    text = re.sub(r'("(?:\\.|[^"\\])*")|//[^\n]*|/\*.*?\*/', lambda m: m.group(1) or "", text, flags=re.S)
    text = re.sub(r",(\s*[}\]])", r"\1", text)
    return json.loads(text)


def name_of(kind, key):
    return LANG[f"{kind}.{NS}.{key}"]


# ---------------------------------------------------------------- manifests

def manifests():
    write(BP / "manifest.json", {
        "format_version": 2,
        "header": {
            "name": "Elementals 3.7",
            "description": "Five elements: potions, weapons, temples with bosses, the Aether and the Lightning Dimension.",
            "uuid": uid("bp"),
            "version": VERSION,
            "min_engine_version": MIN_ENGINE,
        },
        "modules": [
            {"type": "data", "uuid": uid("bp-data"), "version": VERSION},
            {"type": "script", "language": "javascript", "uuid": uid("bp-script"), "entry": "scripts/main.js", "version": VERSION},
        ],
        "dependencies": [
            {"module_name": "@minecraft/server", "version": SCRIPT_API},
            {"module_name": "@minecraft/server-ui", "version": SCRIPT_UI_API},
            {"uuid": uid("rp"), "version": VERSION},
        ],
    })
    write(RP / "manifest.json", {
        "format_version": 2,
        "header": {
            "name": "Elementals 3.7 Resources",
            "description": "Textures, models and sounds for Elementals.",
            "uuid": uid("rp"),
            "version": VERSION,
            "min_engine_version": MIN_ENGINE,
        },
        "modules": [{"type": "resources", "uuid": uid("rp-res"), "version": VERSION}],
        "dependencies": [{"uuid": uid("bp"), "version": VERSION}],
    })
    for pack in (BP, RP):
        icon = Image.open(JAVA / "assets/elementals/icon.png").convert("RGBA").resize((128, 128), Image.NEAREST)
        icon.save(pack / "pack_icon.png")


# ---------------------------------------------------------------- textures

terrain = {}
item_textures = {}


def copy_tex(src, dest):
    dest.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(src, dest)


def block_texture(key, file=None):
    copy_tex(JTEX / f"block/{file or key}.png", RP / f"textures/blocks/{file or key}.png")
    terrain[f"{NS}_{file or key}"] = {"textures": f"textures/blocks/{file or key}"}
    return f"{NS}_{file or key}"


def item_texture(key, image=None):
    dest = RP / f"textures/items/{key}.png"
    dest.parent.mkdir(parents=True, exist_ok=True)
    if image is not None:
        image.save(dest)
    else:
        copy_tex(JTEX / f"item/{key}.png", dest)
    item_textures[f"{NS}_{key}"] = {"textures": f"textures/items/{key}"}
    return f"{NS}_{key}"


def compass_icon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse((1, 1, 14, 14), fill=(110, 72, 30, 255))
    d.ellipse((2, 2, 13, 13), fill=(196, 150, 70, 255))
    d.ellipse((3, 3, 12, 12), fill=(232, 222, 190, 255))
    for x, y, c in [(7, 4, (60, 200, 120)), (8, 4, (60, 200, 120)), (7, 5, (60, 200, 120)), (8, 5, (40, 170, 100)),
                    (7, 6, (220, 60, 60)), (8, 6, (190, 40, 40)), (7, 9, (90, 90, 110)), (8, 9, (70, 70, 90)),
                    (7, 10, (90, 90, 110)), (8, 10, (70, 70, 90))]:
        img.putpixel((x, y), c + (255,))
    for x, y in [(7, 7), (8, 7), (7, 8), (8, 8)]:
        img.putpixel((x, y), (60, 40, 20, 255))
    # Five element dots around the dial.
    for (x, y), c in zip([(4, 4), (11, 4), (3, 9), (12, 9), (7, 12)],
                         [(230, 70, 30), (220, 230, 240), (50, 110, 230), (240, 220, 60), (70, 170, 60)]):
        img.putpixel((x, y), c + (255,))
    return img


def lightning_particle_texture():
    img = Image.new("RGBA", (16, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    pts = [(9, 0), (6, 14), (10, 18), (5, 34), (9, 38), (4, 52), (7, 56), (6, 63)]
    d.line(pts, fill=(170, 200, 255, 160), width=4)
    d.line(pts, fill=(255, 255, 255, 255), width=2)
    out = RP / "textures/particle/elementals_lightning.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)
    dot = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    ImageDraw.Draw(dot).ellipse((0, 0, 7, 7), fill=(255, 255, 255, 255))
    dot.save(RP / "textures/particle/elementals_mark.png")


def glyphs():
    """The element slot: glyph_E1.png holds 16x16 cells for \\uE100 to \\uE1FF; E100 is the empty slot."""
    cell = 32
    sheet = Image.new("RGBA", (cell * 16, cell * 16), (0, 0, 0, 0))
    slot = Image.open(JTEX / "gui/element_slot.png").convert("RGBA")
    for i, element in enumerate([None] + ELEMENTS):
        tile = Image.new("RGBA", (22, 22), (0, 0, 0, 0))
        tile.alpha_composite(slot)
        if element:
            tile.alpha_composite(Image.open(JTEX / f"gui/element/{element}.png").convert("RGBA"), (3, 3))
        tile = tile.resize((tile.width, tile.height), Image.NEAREST)
        sheet.alpha_composite(tile, (i * cell + (cell - 22) // 2, (cell - 22) // 2))
    out = RP / "font/glyph_E1.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)


# ---------------------------------------------------------------- blocks

def destructible(seconds):
    return {"seconds_to_destroy": seconds}


def tool_tag(tool):
    return {f"tag:minecraft:is_{tool}_item_destructible": {}} if tool else {}


def simple_block(key, texture, seconds, tool="pickaxe", sound="stone", light=0, render="opaque", map_color="#808080",
                 extra=None, loot=None, category="construction", group=None):
    comps = {
        "minecraft:destructible_by_mining": destructible(seconds),
        "minecraft:destructible_by_explosion": {"explosion_resistance": seconds * 3},
        "minecraft:material_instances": texture if isinstance(texture, dict) else {"*": {"texture": texture, "render_method": render}},
        "minecraft:map_color": map_color,
        "minecraft:geometry": "minecraft:geometry.full_block",
        **tool_tag(tool),
    }
    if light:
        comps["minecraft:light_emission"] = light
    if render != "opaque":
        comps["minecraft:light_dampening"] = 0
    if loot:
        comps["minecraft:loot"] = loot
    if extra:
        comps.update(extra)
    desc = {"identifier": f"{NS}:{key}", "menu_category": {"category": category}}
    if group:
        desc["menu_category"]["group"] = group
    return {"format_version": FORMAT_BLOCK, "minecraft:block": {"description": desc, "components": comps}}, sound


def blocks():
    defs = {}
    sounds = {}

    def add(key, block_and_sound):
        block, sound = block_and_sound
        defs[key] = block
        sounds[f"{NS}:{key}"] = {"sound": sound}

    add("elemental_ore", simple_block("elemental_ore", block_texture("elemental_ore"), 3, map_color="#6a6a7a",
                                      loot="loot_tables/blocks/elemental_ore.json", category="nature", group="minecraft:itemGroup.name.ore"))
    colors = {"fire": "#d0461e", "wind": "#e6eef2", "water": "#2e64d8", "lightning": "#ecd23a", "earth": "#4e9a3a"}
    for e in ELEMENTS:
        add(f"{e}_block", simple_block(f"{e}_block", block_texture(f"{e}_block"), 5, map_color=colors[e],
                                       light=10 if e in ("fire", "lightning") else 0, sound="metal"))
        tex = block_texture(f"temple_core_{e}")
        add(f"{e}_temple_core", simple_block(f"{e}_temple_core", tex, 0, tool=None, light=12, map_color=colors[e],
                                             extra={"minecraft:destructible_by_mining": False,
                                                    "minecraft:destructible_by_explosion": False,
                                                    "minecraft:display_name": "tile.elementals:temple_core.name"},
                                             loot="loot_tables/empty.json", category="none"))

    grass_top, grass_side, adirt = block_texture("aether_grass_top"), block_texture("aether_grass_side"), block_texture("aether_dirt")
    add("aether_grass", simple_block("aether_grass", {"*": {"texture": grass_side}, "up": {"texture": grass_top}, "down": {"texture": adirt}},
                                     0.6, tool="shovel", sound="grass", map_color="#7fd0a8", category="nature"))
    add("aether_dirt", simple_block("aether_dirt", adirt, 0.5, tool="shovel", sound="gravel", map_color="#a89a7a", category="nature"))
    for key in ["holystone", "polished_holystone", "holystone_bricks", "storm_stone", "polished_storm_stone", "storm_stone_bricks"]:
        add(key, simple_block(key, block_texture(key), 1.5, map_color="#d8d8de" if "holy" in key else "#3a3d4a",
                              category="nature" if key in ("holystone", "storm_stone") else "construction"))
    add("charged_stone", simple_block("charged_stone", block_texture("charged_stone"), 2, light=7, map_color="#c8b030"))
    add("sky_crystal", simple_block("sky_crystal", block_texture("sky_crystal"), 2, light=9, sound="glass", map_color="#9be8ff", category="nature"))

    log_side, log_top = block_texture("skyroot_log"), block_texture("skyroot_log_top")
    log, s = simple_block("skyroot_log", {"*": {"texture": log_side}, "up": {"texture": log_top}, "down": {"texture": log_top}},
                          2, tool="axe", sound="wood", map_color="#b8a070", category="nature", group="minecraft:itemGroup.name.log")
    log["minecraft:block"]["description"]["traits"] = {"minecraft:placement_position": {"enabled_states": ["minecraft:block_face"]}}
    log["minecraft:block"]["permutations"] = [
        {"condition": "q.block_state('minecraft:block_face') == 'east' || q.block_state('minecraft:block_face') == 'west'",
         "components": {"minecraft:transformation": {"rotation": [0, 0, 90]}}},
        {"condition": "q.block_state('minecraft:block_face') == 'north' || q.block_state('minecraft:block_face') == 'south'",
         "components": {"minecraft:transformation": {"rotation": [90, 0, 0]}}},
    ]
    add("skyroot_log", (log, s))
    add("skyroot_planks", simple_block("skyroot_planks", block_texture("skyroot_planks"), 2, tool="axe", sound="wood", map_color="#d8c08a",
                                       group="minecraft:itemGroup.name.planks"))
    add("skyroot_leaves", simple_block("skyroot_leaves", block_texture("skyroot_leaves"), 0.2, tool="hoe", sound="grass",
                                       render="alpha_test", map_color="#9ff0c0", loot="loot_tables/empty.json", category="nature",
                                       group="minecraft:itemGroup.name.leaves"))
    add("sky_glass", simple_block("sky_glass", block_texture("sky_glass"), 0.3, tool=None, sound="glass", render="blend", map_color="#c0f0ff",
                                  group="minecraft:itemGroup.name.glass"))
    add("fulgurite_glass", simple_block("fulgurite_glass", block_texture("fulgurite_glass"), 0.3, tool=None, sound="glass", render="blend",
                                        map_color="#e8d890", group="minecraft:itemGroup.name.glass"))
    soil_top, soil_side, sdirt = block_texture("storm_soil_top"), block_texture("storm_soil_side"), block_texture("storm_dirt")
    add("storm_soil", simple_block("storm_soil", {"*": {"texture": soil_side}, "up": {"texture": soil_top}, "down": {"texture": sdirt}},
                                   0.6, tool="shovel", sound="grass", map_color="#4a5a6a", category="nature"))
    add("storm_dirt", simple_block("storm_dirt", sdirt, 0.5, tool="shovel", sound="gravel", map_color="#4a4450", category="nature"))
    add("storm_sand", simple_block("storm_sand", block_texture("storm_sand"), 0.5, tool="shovel", sound="sand", map_color="#8a8070", category="nature"))

    plant = {"minecraft:geometry": f"geometry.{NS}_cross",
             "minecraft:collision_box": False,
             "minecraft:selection_box": {"origin": [-5, 0, -5], "size": [10, 12, 10]},
             "minecraft:placement_filter": {"conditions": [{"allowed_faces": ["up"], "block_filter": [
                 f"{NS}:aether_grass", f"{NS}:aether_dirt", f"{NS}:storm_soil", f"{NS}:storm_dirt",
                 "minecraft:grass_block", "minecraft:dirt"]}]}}
    for key in ["skybloom", "storm_shrub"]:
        add(key, simple_block(key, block_texture(key), 0, tool=None, sound="grass", render="alpha_test", map_color="#a0e0a0",
                              extra=plant, category="nature", group="minecraft:itemGroup.name.flower" if key == "skybloom" else None))

    for key, color in [("aether_portal", "#ffe080"), ("lightning_portal", "#b0c0ff")]:
        tex = block_texture(key)
        block, s = simple_block(key, tex, 0, tool=None, sound="glass", render="blend", light=11, map_color=color, loot="loot_tables/empty.json",
                                category="none",
                                extra={"minecraft:geometry": f"geometry.{NS}_portal",
                                       "minecraft:collision_box": False,
                                       "minecraft:selection_box": {"origin": [-8, 0, -2], "size": [16, 16, 4]},
                                       "minecraft:destructible_by_mining": destructible(0)})
        block["minecraft:block"]["description"]["states"] = {f"{NS}:axis": ["x", "z"]}
        block["minecraft:block"]["permutations"] = [
            {"condition": f"q.block_state('{NS}:axis') == 'z'", "components": {"minecraft:transformation": {"rotation": [0, 90, 0]}}}]
        add(key, (block, s))

    for key, block in defs.items():
        write(BP / f"blocks/{key}.json", block)
    write(RP / "blocks.json", {"format_version": [1, 1, 0], **sounds})
    write(RP / "textures/terrain_texture.json", {"resource_pack_name": "elementals", "texture_name": "atlas.terrain", "padding": 8,
                                                 "num_mip_levels": 4, "texture_data": terrain})
    geometry()
    return list(defs)


def geometry():
    write(RP / f"models/blocks/{NS}_portal.geo.json", {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": f"geometry.{NS}_portal", "texture_width": 16, "texture_height": 16},
            "bones": [{"name": "portal", "pivot": [0, 0, 0], "cubes": [
                {"origin": [-8, 0, -2], "size": [16, 16, 4], "uv": {
                    "north": {"uv": [0, 0], "uv_size": [16, 16]}, "south": {"uv": [0, 0], "uv_size": [16, 16]},
                    "east": {"uv": [6, 0], "uv_size": [4, 16]}, "west": {"uv": [6, 0], "uv_size": [4, 16]},
                    "up": {"uv": [0, 6], "uv_size": [16, 4]}, "down": {"uv": [0, 6], "uv_size": [16, 4]}}}]}],
        }],
    })
    write(RP / f"models/blocks/{NS}_cross.geo.json", {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": f"geometry.{NS}_cross", "texture_width": 16, "texture_height": 16},
            "bones": [{"name": "cross", "pivot": [0, 0, 0], "cubes": [
                {"origin": [-8, 0, 0], "size": [16, 16, 0], "pivot": [0, 0, 0], "rotation": [0, 45, 0],
                 "uv": {"north": {"uv": [0, 0], "uv_size": [16, 16]}, "south": {"uv": [16, 0], "uv_size": [-16, 16]}}},
                {"origin": [-8, 0, 0], "size": [16, 16, 0], "pivot": [0, 0, 0], "rotation": [0, -45, 0],
                 "uv": {"north": {"uv": [0, 0], "uv_size": [16, 16]}, "south": {"uv": [16, 0], "uv_size": [-16, 16]}}}]}],
        }],
    })


# ---------------------------------------------------------------- items

def item(key, comps, category="items", group=None, texture=None):
    comps = {"minecraft:icon": texture or item_texture(key), "minecraft:display_name": {"value": f"item.{NS}:{key}.name"}, **comps}
    desc = {"identifier": f"{NS}:{key}", "menu_category": {"category": category}}
    if group:
        desc["menu_category"]["group"] = group
    write(BP / f"items/{key}.json", {"format_version": FORMAT_ITEM, "minecraft:item": {"description": desc, "components": comps}})


def items():
    item("elemental_stick", {})
    for e in ELEMENTS:
        item(f"{e}_ore", {})
        item(f"{e}_potion", {
            "minecraft:max_stack_size": 1,
            "minecraft:food": {"can_always_eat": True, "nutrition": 0, "saturation_modifier": 0, "using_converts_to": "minecraft:glass_bottle"},
            "minecraft:use_animation": "drink",
            "minecraft:use_modifiers": {"use_duration": 1.6, "movement_modifier": 0.35},
            "minecraft:glint": True,
        }, group="minecraft:itemGroup.name.potion")

    weapon = {"minecraft:max_stack_size": 1, "minecraft:hand_equipped": True}
    item("fire_sword", {**weapon, "minecraft:damage": 11, "minecraft:durability": {"max_durability": 2031},
                        "minecraft:enchantable": {"slot": "sword", "value": 15},
                        "minecraft:can_destroy_in_creative": False,
                        "minecraft:tags": {"tags": ["minecraft:is_sword", "minecraft:is_tool"]},
                        "minecraft:repairable": {"repair_items": [{"items": [f"{NS}:fire_ore"], "repair_amount": "context.other->q.remaining_durability + 0.12 * context.other->q.max_durability"}]}},
         category="equipment", group="minecraft:itemGroup.name.sword")
    item("wind_mace", {**weapon, "minecraft:damage": 5, "minecraft:durability": {"max_durability": 500},
                       "minecraft:enchantable": {"slot": "sword", "value": 15},
                       "minecraft:can_destroy_in_creative": False,
                       "minecraft:tags": {"tags": ["minecraft:is_tool"]}},
         category="equipment", group="minecraft:itemGroup.name.sword")
    item("water_trident", {**weapon, "minecraft:damage": 8, "minecraft:durability": {"max_durability": 250},
                           "minecraft:enchantable": {"slot": "spear", "value": 1},
                           "minecraft:can_destroy_in_creative": False,
                           "minecraft:use_animation": "spear",
                           "minecraft:use_modifiers": {"use_duration": 3600, "movement_modifier": 0.35}},
         category="equipment")
    item("lightning_bow", {"minecraft:max_stack_size": 1, "minecraft:durability": {"max_durability": 384},
                           "minecraft:enchantable": {"slot": "bow", "value": 1},
                           "minecraft:use_animation": "bow",
                           "minecraft:use_modifiers": {"use_duration": 3600, "movement_modifier": 0.35}},
         category="equipment", group="minecraft:itemGroup.name.bow")
    for piece, slot, prot, dur in [("helmet", "head", 5, 407), ("chestplate", "chest", 10, 592),
                                   ("leggings", "legs", 8, 555), ("boots", "feet", 5, 481)]:
        item(f"earth_{piece}", {
            "minecraft:max_stack_size": 1,
            "minecraft:wearable": {"slot": f"slot.armor.{slot}", "protection": prot},
            "minecraft:durability": {"max_durability": dur},
            "minecraft:enchantable": {"slot": "armor_torso" if slot == "chest" else f"armor_{slot}", "value": 15},
            "minecraft:repairable": {"repair_items": [{"items": [f"{NS}:earth_ore"], "repair_amount": "context.other->q.remaining_durability + 0.25 * context.other->q.max_durability"}]},
            "minecraft:tags": {"tags": ["minecraft:is_armor", "minecraft:trimmable_armors"]},
        }, category="equipment", group=f"minecraft:itemGroup.name.{piece}")
    item("flint_and_copper", {"minecraft:max_stack_size": 1, "minecraft:durability": {"max_durability": 64}}, category="equipment")
    item("temple_compass", {"minecraft:max_stack_size": 1}, texture=item_texture("temple_compass", compass_icon()), category="equipment")
    # The books open as forms when used (scripts/books.js).
    for book in ["guide_book", "pvp_book"]:
        item(book, {"minecraft:max_stack_size": 1, "minecraft:glint": True,
                    "minecraft:use_modifiers": {"use_duration": 0.05, "movement_modifier": 1.0},
                    "minecraft:cooldown": {"category": f"{NS}:book", "duration": 0.5}}, texture="book_written")

    write(RP / "textures/item_texture.json", {"resource_pack_name": "elementals", "texture_name": "atlas.items", "texture_data": item_textures})

    # Worn Earth Armor.
    copy_tex(JTEX / "entity/equipment/humanoid/earth.png", RP / "textures/models/armor/earth_1.png")
    copy_tex(JTEX / "entity/equipment/humanoid_leggings/earth.png", RP / "textures/models/armor/earth_2.png")
    for piece in ["helmet", "chestplate", "leggings", "boots"]:
        a = sample(f"rp/attachables/diamond_{piece}.json")
        desc = a["minecraft:attachable"]["description"]
        desc["identifier"] = f"{NS}:earth_{piece}"
        desc["textures"]["default"] = "textures/models/armor/earth_2" if piece == "leggings" else "textures/models/armor/earth_1"
        write(RP / f"attachables/earth_{piece}.json", a)


# ---------------------------------------------------------------- entities

def strip(components, *names):
    for n in names:
        components.pop(n, None)


def set_family(components, *families):
    components["minecraft:type_family"] = {"family": list(families)}


def entity_bp(base, ident, runtime=True):
    data = sample(f"bp/entities/{base}.json")
    e = data["minecraft:entity"]
    e["description"]["identifier"] = f"{NS}:{ident}"
    if runtime:
        e["description"]["runtime_identifier"] = f"minecraft:{base}"
    e["description"]["is_spawnable"] = True
    e["description"]["is_summonable"] = True
    return data, e


def entity_rp(base, ident, texture=None, egg=None, default_controller=False):
    data = sample(f"rp/entity/{base}.entity.json")
    d = data["minecraft:client_entity"]["description"]
    d["identifier"] = f"{NS}:{ident}"
    if texture:
        dest = RP / f"textures/entity/{ident}.png"
        copy_tex(JTEX / f"entity/{texture}.png", dest)
        for k in list(d["textures"]):
            if not k.startswith("cracked") and k != "loyalty_rope":
                d["textures"][k] = f"textures/entity/{ident}"
    if default_controller:
        mat = next(iter(d["materials"].values()))
        geo_key = "sheared" if "sheared" in d["geometry"] else "default"
        d["materials"] = {"default": mat}
        d["geometry"] = {"default": d["geometry"][geo_key]}
        d["textures"] = {"default": d["textures"].get("default") or next(iter(d["textures"].values()))}
        d["render_controllers"] = ["controller.render.default"]
    if egg:
        d["spawn_egg"] = {"base_color": egg[0], "overlay_color": egg[1]}
    else:
        d.pop("spawn_egg", None)
    write(RP / f"entity/{ident}.entity.json", data)


def health(c, value):
    c["minecraft:health"] = {"value": value, "max": value}


def attack(c, damage):
    c["minecraft:attack"] = {"damage": damage}


def mob_loot(name, pools):
    write(BP / f"loot_tables/entities/{name}.json", {"pools": pools})
    return f"loot_tables/entities/{name}.json"


def entry(item_id, lo=1, hi=1):
    e = {"type": "item", "name": item_id, "weight": 1}
    if (lo, hi) != (1, 1):
        e["functions"] = [{"function": "set_count", "count": {"min": lo, "max": hi}}]
    return {"rolls": 1, "entries": [e]}


BOSSES = {
    "fire": ("blaze", 2.5, 14, "#d0461e", "#ffb020"),
    "wind": ("breeze", 2.5, 12, "#e6eef2", "#8fb0ff"),
    "water": ("elder_guardian", 1.5, 12, "#2e64d8", "#6ad0c0"),
    "lightning": ("evocation_illager", 2.0, 12, "#ecd23a", "#4a4060"),
    "earth": ("ravager", 1.5, 20, "#4e9a3a", "#6a4a2a"),
}


def entities():
    # Cloud Sheep
    data, e = entity_bp("sheep", "cloud_sheep")
    c = e["components"]
    c["minecraft:loot"] = {"table": mob_loot("cloud_sheep", [entry("minecraft:white_wool"), entry("minecraft:mutton", 1, 2)])}
    write(BP / "entities/cloud_sheep.json", data)
    entity_rp("sheep", "cloud_sheep", "cloud_sheep", ("#f4f8ff", "#b8d8ff"), default_controller=True)

    # Sky Glider (parrot that cannot be tamed)
    data, e = entity_bp("parrot", "sky_glider")
    c = e["components"]
    strip(c, "minecraft:tameable", "minecraft:sittable", "minecraft:behavior.follow_owner", "minecraft:behavior.stay_while_sitting",
          "minecraft:behavior.mount_pathing", "minecraft:behavior.follow_mob")
    c["minecraft:loot"] = {"table": mob_loot("sky_glider", [entry("minecraft:feather", 0, 2)])}
    write(BP / "entities/sky_glider.json", data)
    entity_rp("parrot", "sky_glider", "sky_glider", ("#9fe8ff", "#ffffff"), default_controller=True)

    # Storm Wisp (floats like a blaze; zaps from a distance through the script instead of shooting)
    data, e = entity_bp("blaze", "storm_wisp")
    c = e["components"]
    health(c, 16)
    e["component_groups"].pop("ranged_mode", None)
    c["minecraft:follow_range"] = {"value": 32, "max": 32}
    c["minecraft:loot"] = {"table": mob_loot("storm_wisp", [entry("minecraft:glowstone_dust", 0, 2)])}
    strip(c, "minecraft:hurt_on_condition")
    write(BP / "entities/storm_wisp.json", data)
    entity_rp("blaze", "storm_wisp", "storm_wisp", ("#a0c0ff", "#ffffff"))

    # Spark
    data, e = entity_bp("silverfish", "spark")
    c = e["components"]
    health(c, 10)
    attack(c, 3)
    c["minecraft:movement"] = {"value": 0.4}
    c["minecraft:loot"] = {"table": mob_loot("spark", [entry("minecraft:redstone", 0, 1)])}
    write(BP / "entities/spark.json", data)
    entity_rp("silverfish", "spark", "spark", ("#ffe040", "#ffffff"))

    # Storm Golem (hostile)
    data, e = entity_bp("iron_golem", "storm_golem")
    c = e["components"]
    health(c, 60)
    attack(c, 10)
    c["minecraft:movement"] = {"value": 0.18}
    c["minecraft:loot"] = {"table": mob_loot("storm_golem", [entry("minecraft:copper_ingot", 2, 5)])}
    c["minecraft:behavior.nearest_attackable_target"] = {"priority": 2, "must_see": True, "reselect_targets": True, "within_radius": 24,
                                                         "entity_types": [{"filters": {"test": "is_family", "subject": "other", "value": "player"}, "max_dist": 24}]}
    c["minecraft:behavior.hurt_by_target"] = {"priority": 1}
    set_family(c, "storm_golem", "monster", "mob")
    for g in e.get("component_groups", {}).values():
        g.pop("minecraft:behavior.nearest_attackable_target", None)
    e["description"]["spawn_category"] = "monster"
    write(BP / "entities/storm_golem.json", data)
    entity_rp("iron_golem", "storm_golem", "storm_golem", ("#3a3d4a", "#ecd23a"))

    # Bosses
    for element, (base, scale, damage, c1, c2) in BOSSES.items():
        data, e = entity_bp(base, f"{element}_boss")
        c = e["components"]
        health(c, 300)
        attack(c, damage)
        c["minecraft:scale"] = {"value": scale}
        c["minecraft:boss"] = {"hud_range": 48, "name": f"entity.{NS}:{element}_boss.name", "should_darken_sky": False}
        c["minecraft:knockback_resistance"] = {"value": 1.0}
        c["minecraft:follow_range"] = {"value": 48, "max": 48}
        c["minecraft:persistent"] = {}
        c["minecraft:experience_reward"] = {"on_death": "150"}
        c["minecraft:loot"] = {"table": "loot_tables/empty.json"}
        strip(c, "minecraft:despawn")
        fam = c.get("minecraft:type_family", {"family": []})["family"]
        fam = [f for f in fam if f not in ("illager", "raider", "pillager")]
        c["minecraft:type_family"] = {"family": fam + ["elementals_boss", "monster", "mob"]}
        if element == "fire":
            c["minecraft:fire_immune"] = {}
        if element in ("fire", "water"):
            c["minecraft:damage_sensor"] = {"triggers": [{"cause": "fall", "deals_damage": "no"},
                                                         {"cause": "drowning", "deals_damage": "no"}]}
        for g in e.get("component_groups", {}).values():
            strip(g, "minecraft:despawn", "minecraft:health", "minecraft:scale", "minecraft:loot")
        write(BP / f"entities/{element}_boss.json", data)
        entity_rp(base, f"{element}_boss", egg=(c1, c2))

    # Water Trident projectile (the script applies its damage and Loyalty)
    data, e = entity_bp("thrown_trident", "water_trident_projectile", runtime=False)
    c = e["components"]
    c["minecraft:projectile"]["on_hit"].pop("impact_damage", None)
    c["minecraft:projectile"]["on_hit"]["stick_in_ground"] = {"shake_time": 0}
    set_family(c, "projectile", "elementals_trident")
    e["description"]["is_spawnable"] = False
    write(BP / "entities/water_trident_projectile.json", data)
    arrow = sample("rp/entity/arrow.entity.json")
    d = arrow["minecraft:client_entity"]["description"]
    d["identifier"] = f"{NS}:water_trident_projectile"
    d["materials"] = {"default": "entity_alphatest"}
    d["textures"] = {"default": "textures/entity/trident"}
    d["geometry"] = {"default": "geometry.trident"}
    d["render_controllers"] = ["controller.render.default"]
    write(RP / "entity/water_trident_projectile.entity.json", arrow)

    write(BP / "loot_tables/empty.json", {"pools": []})
    write(BP / "loot_tables/blocks/elemental_ore.json", {"pools": [entry(f"{NS}:elemental_ore")]})

    spawn_rules()


def spawn_rules():
    def rule(ident, biome_tag, weight, herd, category="monster", surface=True):
        conditions = {"minecraft:spawns_on_surface": {}, "minecraft:brightness_filter": {"min": 0, "max": 15, "adjust_for_weather": False},
                      "minecraft:weight": {"default": weight}, "minecraft:herd": {"min_size": herd[0], "max_size": herd[1]},
                      "minecraft:biome_filter": {"test": "has_biome_tag", "value": biome_tag}}
        if category == "monster":
            conditions["minecraft:difficulty_filter"] = {"min": "easy", "max": "hard"}
        write(BP / f"spawn_rules/{ident}.json", {"format_version": "1.8.0", "minecraft:spawn_rules": {
            "description": {"identifier": f"{NS}:{ident}", "population_control": category}, "conditions": [conditions]}})

    rule("spark", "storm_plains", 60, (2, 4))
    rule("storm_golem", "storm_plains", 20, (1, 1))


# ---------------------------------------------------------------- world generation

def worldgen():
    write(BP / "biomes/storm_plains.biome.json", {
        "format_version": "1.21.110",
        "minecraft:biome": {
            "description": {"identifier": f"{NS}:storm_plains"},
            "components": {
                "minecraft:climate": {"downfall": 0.9, "snow_accumulation": [0.0, 0.0], "temperature": 0.7},
                "minecraft:surface_builder": {"builder": {
                    "type": "minecraft:overworld", "sea_floor_depth": 7, "sea_floor_material": f"{NS}:storm_sand",
                    "foundation_material": f"{NS}:storm_stone", "mid_material": f"{NS}:storm_dirt",
                    "top_material": f"{NS}:storm_soil", "sea_material": "minecraft:water"}},
                "minecraft:replace_biomes": {"replacements": [{
                    "dimension": "minecraft:overworld",
                    "targets": ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:savanna"],
                    "amount": 0.2, "noise_frequency_scale": 0.5}]},
                "minecraft:tags": {"tags": ["overworld", "storm_plains", "monster", "plains"]},
            },
        },
    })
    write(RP / "biomes/storm_plains.client_biome.json", {
        "format_version": "1.21.120",
        "minecraft:client_biome": {
            "description": {"identifier": f"{NS}:storm_plains"},
            "components": {
                "minecraft:sky_color": {"sky_color": "#4a5068"},
                "minecraft:fog_appearance": {"fog_identifier": "minecraft:fog_swampland"},
                "minecraft:water_appearance": {"surface_color": "#3a4a7a"},
                "minecraft:grass_appearance": {"color": "#5a6a78"},
                "minecraft:foliage_appearance": {"color": "#5a6a78"},
            },
        },
    })

    write(BP / "features/elemental_ore_feature.json", {"format_version": "1.13.0", "minecraft:ore_feature": {
        "description": {"identifier": f"{NS}:elemental_ore_feature"}, "count": 4,
        "replace_rules": [{"places_block": f"{NS}:elemental_ore",
                           "may_replace": ["minecraft:stone", "minecraft:deepslate", "minecraft:tuff", f"{NS}:storm_stone"]}]}})
    write(BP / "feature_rules/elemental_ore_rule.json", {"format_version": "1.13.0", "minecraft:feature_rules": {
        "description": {"identifier": f"{NS}:elemental_ore_rule", "places_feature": f"{NS}:elemental_ore_feature"},
        "conditions": {"placement_pass": "underground_pass",
                       "minecraft:biome_filter": [{"test": "has_biome_tag", "operator": "==", "value": "overworld"}]},
        "distribution": {"iterations": 12, "coordinate_eval_order": "zyx",
                         "x": {"distribution": "uniform", "extent": [0, 16]},
                         "y": {"distribution": "triangle", "extent": [-64, 16]},
                         "z": {"distribution": "uniform", "extent": [0, 16]}}}})
    # Lightning Dimension decoration: charged spires and storm shrubs.
    write(BP / "features/storm_shrub_feature.json", {"format_version": "1.13.0", "minecraft:single_block_feature": {
        "description": {"identifier": f"{NS}:storm_shrub_feature"}, "places_block": f"{NS}:storm_shrub",
        "enforce_placement_rules": False, "enforce_survivability_rules": False,
        "may_attach_to": {"bottom": [f"{NS}:storm_soil"]}}})
    write(BP / "feature_rules/storm_shrub_rule.json", {"format_version": "1.13.0", "minecraft:feature_rules": {
        "description": {"identifier": f"{NS}:storm_shrub_rule", "places_feature": f"{NS}:storm_shrub_feature"},
        "conditions": {"placement_pass": "surface_pass",
                       "minecraft:biome_filter": [{"test": "has_biome_tag", "operator": "==", "value": "storm_plains"}]},
        "distribution": {"iterations": 6, "x": {"distribution": "uniform", "extent": [0, 16]},
                         "y": "query.heightmap(variable.worldx, variable.worldz)",
                         "z": {"distribution": "uniform", "extent": [0, 16]}}}})
    write(BP / "features/charged_spire_feature.json", {"format_version": "1.13.0", "minecraft:single_block_feature": {
        "description": {"identifier": f"{NS}:charged_spire_feature"}, "places_block": f"{NS}:charged_stone",
        "enforce_placement_rules": False, "enforce_survivability_rules": False,
        "may_attach_to": {"bottom": [f"{NS}:storm_soil", f"{NS}:charged_stone"]}}})
    write(BP / "feature_rules/charged_spire_rule.json", {"format_version": "1.13.0", "minecraft:feature_rules": {
        "description": {"identifier": f"{NS}:charged_spire_rule", "places_feature": f"{NS}:charged_spire_feature"},
        "conditions": {"placement_pass": "surface_pass",
                       "minecraft:biome_filter": [{"test": "has_biome_tag", "operator": "==", "value": "storm_plains"}]},
        "distribution": {"iterations": 1, "scatter_chance": 15, "x": {"distribution": "uniform", "extent": [0, 16]},
                         "y": "query.heightmap(variable.worldx, variable.worldz)",
                         "z": {"distribution": "uniform", "extent": [0, 16]}}}})


# ---------------------------------------------------------------- recipes

UNLOCK = {"context": "AlwaysUnlocked"}


def ing(value):
    return {"item": value}


def recipes():
    for path in sorted((JAVA / "data/elementals/recipe").glob("*.json")):
        r = json.loads(path.read_text())
        ident = f"{NS}:{path.stem}"
        t = r["type"]
        if t == "minecraft:crafting_shaped":
            out = {"minecraft:recipe_shaped": {
                "description": {"identifier": ident}, "tags": ["crafting_table"], "unlock": UNLOCK, "pattern": r["pattern"],
                "key": {k: ing(v) for k, v in r["key"].items()},
                "result": {"item": r["result"]["id"], "count": r["result"].get("count", 1)}}}
        elif t == "minecraft:crafting_shapeless":
            out = {"minecraft:recipe_shapeless": {
                "description": {"identifier": ident}, "tags": ["crafting_table"], "unlock": UNLOCK,
                "ingredients": [ing(v) for v in r["ingredients"]],
                "result": {"item": r["result"]["id"], "count": r["result"].get("count", 1)}}}
        elif t == "minecraft:smelting":
            out = {"minecraft:recipe_furnace": {
                "description": {"identifier": ident}, "tags": ["furnace"],
                "input": r["ingredient"], "output": r["result"]["id"]}}
        else:
            raise SystemExit(f"unknown recipe type {t} in {path.name}")
        write(BP / f"recipes/{path.stem}.json", {"format_version": "1.20.10", **out})


# ---------------------------------------------------------------- particles, text

def particles():
    lightning_particle_texture()
    write(RP / "particles/lightning.json", {"format_version": "1.10.0", "particle_effect": {
        "description": {"identifier": f"{NS}:lightning", "basic_render_parameters": {
            "material": "particles_add", "texture": "textures/particle/elementals_lightning"}},
        "components": {
            "minecraft:emitter_rate_instant": {"num_particles": 1},
            "minecraft:emitter_lifetime_once": {"active_time": 0.1},
            "minecraft:emitter_shape_point": {"offset": [0, 6, 0]},
            "minecraft:particle_lifetime_expression": {"max_lifetime": 0.35},
            "minecraft:particle_appearance_billboard": {"size": [0.7, 6], "facing_camera_mode": "lookat_y",
                                                        "uv": {"texture_width": 16, "texture_height": 64, "uv": [0, 0], "uv_size": [16, 64]}},
            "minecraft:particle_appearance_lighting": {},
            "minecraft:particle_appearance_tinting": {"color": [1, 1, 1, "1 - v.particle_age / v.particle_lifetime"]},
        }}})
    write(RP / "particles/mark.json", {"format_version": "1.10.0", "particle_effect": {
        "description": {"identifier": f"{NS}:mark", "basic_render_parameters": {
            "material": "particles_alpha", "texture": "textures/particle/elementals_mark"}},
        "components": {
            "minecraft:emitter_rate_instant": {"num_particles": 1},
            "minecraft:emitter_lifetime_once": {"active_time": 0.05},
            "minecraft:emitter_shape_point": {},
            "minecraft:particle_lifetime_expression": {"max_lifetime": 0.3},
            "minecraft:particle_appearance_billboard": {"size": [0.5, 0.5], "facing_camera_mode": "rotate_xyz",
                                                        "uv": {"texture_width": 8, "texture_height": 8, "uv": [0, 0], "uv_size": [8, 8]}},
            "minecraft:particle_appearance_tinting": {"color": ["v.color.r", "v.color.g", "v.color.b", 1]},
        }}})


def texts(block_ids):
    lines = []
    for key, value in LANG.items():
        kind, _, rest = key.partition(".")
        ident = rest.split(".", 1)[1] if "." in rest else rest
        if kind == "block":
            lines.append(f"tile.{NS}:{ident}.name={value}")
        elif kind == "item" and ident.endswith("_spawn_egg"):
            lines.append(f"item.spawn_egg.entity.{NS}:{ident[:-10]}.name={value}")
        elif kind == "item":
            lines.append(f"item.{NS}:{ident}.name={value}")
        elif kind == "entity":
            lines.append(f"entity.{NS}:{ident}.name={value}")
        elif kind == "biome":
            lines.append(f"biome.{NS}:{ident}.name={value}")
    for e in ELEMENTS:
        lines.append(f"tile.{NS}:{e}_temple_core.name={LANG['block.elementals.temple_core']}")
    lines.append(f"entity.{NS}:water_trident_projectile.name={LANG['item.elementals.water_trident']}")
    text = "\n".join(sorted(set(lines))) + "\n"
    for pack in (BP, RP):
        (pack / "texts").mkdir(parents=True, exist_ok=True)
        (pack / "texts/en_US.lang").write_text(text)
        write(pack / "texts/languages.json", ["en_US"])


def main():
    if not SAMPLES:
        raise SystemExit(__doc__)
    for pack in (BP, RP):
        for child in pack.iterdir() if pack.exists() else []:
            if child.name != "scripts":
                shutil.rmtree(child) if child.is_dir() else child.unlink()
    manifests()
    block_ids = blocks()
    items()
    entities()
    worldgen()
    recipes()
    particles()
    glyphs()
    texts(block_ids)


if __name__ == "__main__":
    main()
