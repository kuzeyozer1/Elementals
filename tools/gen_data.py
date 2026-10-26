"""Generates Eldoria's JSON data and asset files.

Run from the repository root:
    python3 tools/gen_data.py <vanilla data/minecraft folder>

The vanilla folder is used for the Overworld terrain shape (Eldoria adds sky islands to it), the day timeline and
the Overworld dimension type (both recolored), and the Nether and End entries of the world preset.
"""
import copy
import json
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent / "src" / "main" / "resources"
DATA = ROOT / "data"
ASSETS = ROOT / "assets"
VANILLA = Path(sys.argv[1])
M = "eldoria"
WOODS = ["silverwood", "duskwood", "sunwood"]
LANG = {"itemGroup.eldoria": "Eldoria"}


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def d(*parts):
    return DATA.joinpath(*parts)


def a(*parts):
    return ASSETS.joinpath(M, *parts)


def name_of(key):
    return " ".join(w.capitalize() for w in key.split("_"))


# ================================================================ blocks: models, states, items, names, loot

BLOCKS = []  # every block id with an item


def block_item(name, model=None):
    write(a("items", name + ".json"), {"model": {"type": "minecraft:model", "model": model or f"{M}:block/{name}"}})


def cube(name, texture=None, title=None, drop=None, count=None):
    write(a("blockstates", name + ".json"), {"variants": {"": {"model": f"{M}:block/{name}"}}})
    write(a("models", "block", name + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": f"{M}:block/{texture or name}"}})
    block_item(name)
    finish(name, title, drop, count=count)


def column(name, side, end, title=None):
    write(a("blockstates", name + ".json"), {"variants": {
        "axis=y": {"model": f"{M}:block/{name}"},
        "axis=z": {"model": f"{M}:block/{name}", "x": 90},
        "axis=x": {"model": f"{M}:block/{name}", "x": 90, "y": 90}}})
    write(a("models", "block", name + ".json"), {"parent": "minecraft:block/cube_column",
                                                  "textures": {"side": f"{M}:block/{side}", "end": f"{M}:block/{end}"}})
    block_item(name)
    finish(name, title)


def grass_block(name, top, side, bottom, drop):
    write(a("blockstates", name + ".json"), {"variants": {"": [{"model": f"{M}:block/{name}", "y": r} for r in (0, 90, 180, 270)]}})
    write(a("models", "block", name + ".json"), {"parent": "minecraft:block/cube_bottom_top",
                                                  "textures": {"top": f"{M}:block/{top}", "side": f"{M}:block/{side}", "bottom": f"{M}:block/{bottom}"}})
    block_item(name)
    finish(name, None, drop, silk=True)


def leaves_block(name, extra_drop=None):
    write(a("blockstates", name + ".json"), {"variants": {"": {"model": f"{M}:block/{name}"}}})
    write(a("models", "block", name + ".json"), {"parent": "minecraft:block/leaves", "textures": {"all": f"{M}:block/{name}"}})
    block_item(name)
    LANG[f"block.{M}.{name}"] = name_of(name)
    wood = name.split("_")[0]
    pools = [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"{M}:{name}", "conditions": [SILK_OR_SHEARS]},
        {"type": "minecraft:item", "name": f"{M}:{wood}_sapling", "conditions": [
            {"condition": "minecraft:survives_explosion"},
            {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.05, 0.0625, 0.083333336, 0.1]}]}]}]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:inverted", "term": SILK_OR_SHEARS}], "entries": [{"type": "minecraft:item", "name": "minecraft:stick",
            "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}}],
            "conditions": [{"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.02, 0.022222223, 0.025, 0.033333335, 0.1]}]}]}]
    if extra_drop:
        pools.append({"rolls": 1, "conditions": [{"condition": "minecraft:inverted", "term": SILK_OR_SHEARS}], "entries": [
            {"type": "minecraft:item", "name": extra_drop, "conditions": [
                {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.03, 0.04, 0.06, 0.1]}]}]})
    write(d(M, "loot_table", "blocks", name + ".json"), {"type": "minecraft:block", "pools": pools})
    BLOCKS.append(name)


def plant(name, title=None, potted=False):
    write(a("blockstates", name + ".json"), {"variants": {"": {"model": f"{M}:block/{name}"}}})
    write(a("models", "block", name + ".json"), {"parent": "minecraft:block/cross", "textures": {"cross": f"{M}:block/{name}"}})
    write(a("items", name + ".json"), {"model": {"type": "minecraft:model", "model": f"{M}:item/{name}"}})
    write(a("models", "item", name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:block/{name}"}})
    finish(name, title)


SILK = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
    {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
SILK_OR_SHEARS = {"condition": "minecraft:any_of", "terms": [
    {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}, SILK]}


def finish(name, title=None, drop=None, silk=False, count=None):
    LANG[f"block.{M}.{name}"] = title or name_of(name)
    BLOCKS.append(name)
    if drop is None:
        entries = [{"type": "minecraft:item", "name": f"{M}:{name}"}]
    else:
        item = {"type": "minecraft:item", "name": drop}
        if count:
            item["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": count[0], "max": count[1]}},
                                 {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                                 {"function": "minecraft:explosion_decay"}]
        entries = [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": f"{M}:{name}", "conditions": [SILK]}, item]}] if (silk or count) else [item]
    write(d(M, "loot_table", "blocks", name + ".json"), {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": entries, "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def mushroom_block(name, title=None):
    write(a("blockstates", name + ".json"), {"variants": {"": {"model": f"{M}:block/{name}"}}})
    write(a("models", "block", name + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": f"{M}:block/{name}"}})
    block_item(name)
    LANG[f"block.{M}.{name}"] = title or name_of(name)
    BLOCKS.append(name)
    write(d(M, "loot_table", "blocks", name + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": f"{M}:{name}", "conditions": [SILK]},
            {"type": "minecraft:item", "name": f"{M}:glowcap", "functions": [
                {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": -4, "max": 2}},
                {"function": "minecraft:limit_count", "limit": {"min": 0}}, {"function": "minecraft:explosion_decay"}]}]}]}]})


def blocks():
    cube("duskstone")
    cube("polished_duskstone")
    cube("duskstone_bricks")
    cube("chiseled_duskstone")
    cube("abyssal_slate")
    cube("abyssal_slate_bricks")
    grass_block("lumen_grass", "lumen_grass_top", "lumen_grass_side", "dusk_soil", f"{M}:dusk_soil")
    cube("dusk_soil")
    cube("twilight_moss")
    cube("amber_sand")
    cube("pearl_sand")
    cube("ash_block")
    cube("ember_rock")
    cube("rimestone")
    cube("frost_crystal")
    cube("mana_crystal_block")
    for wood in WOODS:
        column(f"{wood}_log", f"{wood}_log", f"{wood}_log_top")
        cube(f"{wood}_planks")
        plant(f"{wood}_sapling")
    leaves_block("silverwood_leaves", f"{M}:moonberries")
    leaves_block("duskwood_leaves")
    leaves_block("sunwood_leaves", f"{M}:starfruit")
    mushroom_block("glowcap_stem")
    mushroom_block("blue_glowcap")
    mushroom_block("pink_glowcap")
    for p in ["starbloom", "moonpetal", "emberlily", "frostbell", "glowcap", "whisperfern", "mana_blossom"]:
        plant(p)
    cube("mana_crystal_ore", drop=f"{M}:mana_shard", count=(1, 3))
    cube("mithril_ore", drop=f"{M}:raw_mithril", count=(1, 1))
    cube("sunstone_ore", drop=f"{M}:sunstone_shard", count=(1, 2))
    cube("mithril_block")
    # The Arcane Core: no item, no drop.
    write(a("blockstates", "arcane_core.json"), {"variants": {"": {"model": f"{M}:block/arcane_core"}}})
    write(a("models", "block", "arcane_core.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": f"{M}:block/arcane_core"}})
    LANG[f"block.{M}.arcane_core"] = "Arcane Core"


# ================================================================ items

ITEM_NAMES = {
    "mana_shard": "Mana Shard", "raw_mithril": "Raw Mithril", "mithril_ingot": "Mithril Ingot", "sunstone_shard": "Sunstone Shard",
    "arcane_dust": "Arcane Dust", "archmage_heart": "Heart of the Archmage", "apprentice_staff": "Apprentice Staff",
    "archmage_staff": "Archmage Staff", "mana_potion": "Mana Potion", "starfruit": "Starfruit", "moonberries": "Moonberries",
    "glowcap_stew": "Glowcap Stew",
}
TOOLS = ["sword", "pickaxe", "axe", "shovel", "hoe"]
ARMOR = ["helmet", "chestplate", "leggings", "boots"]
MOBS = {"crystal_golem": "Crystal Golem", "shade": "Shade", "mossback": "Mossback", "ember_imp": "Ember Imp",
        "frost_wraith": "Frost Wraith", "archmage": "Malakar the Archmage"}


def items():
    def model(name, parent="minecraft:item/generated"):
        write(a("models", "item", name + ".json"), {"parent": parent, "textures": {"layer0": f"{M}:item/{name}"}})
        write(a("items", name + ".json"), {"model": {"type": "minecraft:model", "model": f"{M}:item/{name}"}})

    for key, title in ITEM_NAMES.items():
        model(key, "minecraft:item/handheld" if key.endswith("staff") else "minecraft:item/generated")
        LANG[f"item.{M}.{key}"] = title
    for t in TOOLS:
        model(f"mithril_{t}", "minecraft:item/handheld")
        LANG[f"item.{M}.mithril_{t}"] = f"Mithril {t.capitalize()}"
    for p in ARMOR:
        model(f"mithril_{p}")
        LANG[f"item.{M}.mithril_{p}"] = f"Mithril {p.capitalize()}"
    for mob, title in MOBS.items():
        model(f"{mob}_spawn_egg")
        LANG[f"item.{M}.{mob}_spawn_egg"] = f"{title.split(' the ')[0]} Spawn Egg"
        LANG[f"entity.{M}.{mob}"] = title
    LANG[f"entity.{M}.spell_projectile"] = "Spell"
    write(a("equipment", "mithril.json"), {"layers": {"humanoid": [{"texture": f"{M}:mithril"}],
                                                      "humanoid_leggings": [{"texture": f"{M}:mithril"}]}})


# ================================================================ loot: mobs and chests

def drop(item, lo, hi, looting=True):
    funcs = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
    if looting:
        funcs.append({"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                      "count": {"type": "minecraft:uniform", "min": 0, "max": 1}})
    return {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": funcs}]}


def loot():
    write(d(M, "loot_table", "entities", "crystal_golem.json"), {"type": "minecraft:entity", "pools": [
        drop(f"{M}:mana_shard", 2, 5), drop(f"{M}:mana_crystal_block", 0, 1, False)]})
    write(d(M, "loot_table", "entities", "shade.json"), {"type": "minecraft:entity", "pools": [
        drop(f"{M}:arcane_dust", 0, 2), drop("minecraft:ender_pearl", 0, 1)]})
    write(d(M, "loot_table", "entities", "mossback.json"), {"type": "minecraft:entity", "pools": [
        drop("minecraft:leather", 0, 2), drop("minecraft:beef", 1, 3), drop(f"{M}:twilight_moss", 0, 1, False)]})
    write(d(M, "loot_table", "entities", "ember_imp.json"), {"type": "minecraft:entity", "pools": [
        drop("minecraft:blaze_powder", 0, 2), drop(f"{M}:sunstone_shard", 0, 1)]})
    write(d(M, "loot_table", "entities", "frost_wraith.json"), {"type": "minecraft:entity", "pools": [
        drop("minecraft:bone", 0, 2), drop("minecraft:arrow", 0, 2), drop(f"{M}:frost_crystal", 0, 1)]})
    write(d(M, "loot_table", "entities", "archmage.json"), {"type": "minecraft:entity", "pools": []})

    def entry(item, weight, lo=1, hi=1):
        e = {"type": "minecraft:item", "name": item, "weight": weight}
        if hi > 1:
            e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
        return e
    write(d(M, "loot_table", "chests", "wizard_tower.json"), {"type": "minecraft:chest", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 8}, "entries": [
            entry(f"{M}:mana_shard", 20, 2, 6), entry(f"{M}:arcane_dust", 15, 2, 8), entry(f"{M}:mana_potion", 12, 1, 3),
            entry(f"{M}:mithril_ingot", 8, 1, 4), entry(f"{M}:sunstone_shard", 10, 1, 4), entry(f"{M}:starfruit", 10, 2, 5),
            entry(f"{M}:moonberries", 10, 3, 8), entry("minecraft:book", 10, 1, 3), entry("minecraft:experience_bottle", 8, 2, 6),
            entry("minecraft:golden_apple", 3), entry("minecraft:ender_pearl", 6, 1, 3), entry("minecraft:lapis_lazuli", 8, 3, 9)]},
        {"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": f"{M}:apprentice_staff", "weight": 3},
            {"type": "minecraft:item", "name": "minecraft:book", "weight": 3, "functions": [
                {"function": "minecraft:enchant_randomly"}]},
            {"type": "minecraft:item", "name": f"{M}:mithril_sword", "weight": 1},
            {"type": "minecraft:empty", "weight": 3}]}]})


# ================================================================ recipes

def shaped(name, pattern, key, result, count=1, category="misc"):
    write(d(M, "recipe", name + ".json"), {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
                                           "key": key, "result": {"id": result, "count": count}})


def shapeless(name, ingredients, result, count=1, category="misc"):
    write(d(M, "recipe", name + ".json"), {"type": "minecraft:crafting_shapeless", "category": category, "ingredients": ingredients,
                                           "result": {"id": result, "count": count}})


def smelt(name, ingredient, result, xp=0.7, blasting=True):
    for kind, time in [("smelting", 200)] + ([("blasting", 100)] if blasting else []):
        write(d(M, "recipe", f"{name}_{kind}.json"), {"type": f"minecraft:{kind}", "category": "misc", "ingredient": ingredient,
                                                       "result": {"id": result}, "experience": xp, "cookingtime": time})


def recipes():
    e = lambda n: f"{M}:{n}"
    for wood in WOODS:
        shapeless(f"{wood}_planks", [e(f"{wood}_log")], e(f"{wood}_planks"), 4, "building")
    shaped("polished_duskstone", ["##", "##"], {"#": e("duskstone")}, e("polished_duskstone"), 4, "building")
    shaped("duskstone_bricks", ["##", "##"], {"#": e("polished_duskstone")}, e("duskstone_bricks"), 4, "building")
    shaped("abyssal_slate_bricks", ["##", "##"], {"#": e("abyssal_slate")}, e("abyssal_slate_bricks"), 4, "building")
    shapeless("chiseled_duskstone", [e("duskstone_bricks"), e("duskstone_bricks"), e("sunstone_shard")], e("chiseled_duskstone"), 2, "building")
    shaped("mana_crystal_block", ["##", "##"], {"#": e("mana_shard")}, e("mana_crystal_block"), 1, "building")
    shaped("mithril_block", ["###", "###", "###"], {"#": e("mithril_ingot")}, e("mithril_block"), 1, "building")
    shapeless("mithril_ingot_from_block", [e("mithril_block")], e("mithril_ingot"), 9)
    smelt("mithril_ingot_from_raw", e("raw_mithril"), e("mithril_ingot"), 1.0)
    smelt("mithril_ingot_from_ore", e("mithril_ore"), e("mithril_ingot"), 1.0)
    smelt("mana_shard_from_ore", e("mana_crystal_ore"), e("mana_shard"), 0.7)
    smelt("sunstone_shard_from_ore", e("sunstone_ore"), e("sunstone_shard"), 0.7)
    smelt("duskstone_from_bricks", e("duskstone_bricks"), e("duskstone"), 0.1, blasting=False)
    shapeless("arcane_dust", [e("mana_shard")], e("arcane_dust"), 2)
    shapeless("mana_potion", ["minecraft:glass_bottle", e("arcane_dust"), e("arcane_dust"), e("moonberries")], e("mana_potion"), 1, "misc")
    shapeless("glowcap_stew", ["minecraft:bowl", e("glowcap"), e("glowcap"), e("glowcap")], e("glowcap_stew"))
    shaped("apprentice_staff", ["  C", " S ", "S  "], {"C": e("mana_shard"), "S": "minecraft:stick"}, e("apprentice_staff"), 1, "equipment")
    shaped("archmage_staff", ["MHM", " S "], {"H": e("archmage_heart"), "M": e("mithril_ingot"), "S": e("apprentice_staff")},
           e("archmage_staff"), 1, "equipment")
    tool_patterns = {"sword": ["#", "#", "S"], "pickaxe": ["###", " S ", " S "], "axe": ["##", "#S", " S"], "shovel": ["#", "S", "S"],
                     "hoe": ["##", " S", " S"]}
    for t, pattern in tool_patterns.items():
        shaped(f"mithril_{t}", pattern, {"#": e("mithril_ingot"), "S": "minecraft:stick"}, e(f"mithril_{t}"), 1, "equipment")
    for p, pattern in {"helmet": ["###", "# #"], "chestplate": ["# #", "###", "###"], "leggings": ["###", "# #", "# #"],
                       "boots": ["# #", "# #"]}.items():
        shaped(f"mithril_{p}", pattern, {"#": e("mithril_ingot")}, e(f"mithril_{p}"), 1, "equipment")
    # Vanilla basics from Eldoria materials, since vanilla wood and stone are rare here.
    for wood in WOODS:
        shaped(f"crafting_table_from_{wood}", ["##", "##"], {"#": e(f"{wood}_planks")}, "minecraft:crafting_table")
        shaped(f"stick_from_{wood}", ["#", "#"], {"#": e(f"{wood}_planks")}, "minecraft:stick", 4)
        shaped(f"chest_from_{wood}", ["###", "# #", "###"], {"#": e(f"{wood}_planks")}, "minecraft:chest")
        shaped(f"wooden_pickaxe_from_{wood}", ["###", " S ", " S "], {"#": e(f"{wood}_planks"), "S": "minecraft:stick"}, "minecraft:wooden_pickaxe")
        shaped(f"wooden_axe_from_{wood}", ["##", "#S", " S"], {"#": e(f"{wood}_planks"), "S": "minecraft:stick"}, "minecraft:wooden_axe")
        shaped(f"wooden_sword_from_{wood}", ["#", "#", "S"], {"#": e(f"{wood}_planks"), "S": "minecraft:stick"}, "minecraft:wooden_sword")
        shaped(f"wooden_shovel_from_{wood}", ["#", "S", "S"], {"#": e(f"{wood}_planks"), "S": "minecraft:stick"}, "minecraft:wooden_shovel")
        shaped(f"bowl_from_{wood}", ["# #", " # "], {"#": e(f"{wood}_planks")}, "minecraft:bowl", 4)
    for t, pattern in tool_patterns.items():
        shaped(f"stone_{t}_from_duskstone", pattern, {"#": e("duskstone"), "S": "minecraft:stick"}, f"minecraft:stone_{t}", 1, "equipment")
    shaped("furnace_from_duskstone", ["###", "# #", "###"], {"#": e("duskstone")}, "minecraft:furnace")
    shaped("torch_from_sunstone", ["#", "S"], {"#": e("sunstone_shard"), "S": "minecraft:stick"}, "minecraft:torch", 8)
    smelt("glass_from_pearl_sand", e("pearl_sand"), "minecraft:glass", 0.1, blasting=False)
    smelt("glass_from_amber_sand", e("amber_sand"), "minecraft:glass", 0.1, blasting=False)
    smelt("charcoal_from_logs", "#minecraft:logs_that_burn", "minecraft:charcoal", 0.15, blasting=False)


# ================================================================ tags

def tag(path, values, replace=False):
    write(d(*path.split("/")[:-1], path.split("/")[-1] + ".json"), {"replace": replace, "values": values})


def tags():
    e = lambda n: f"{M}:{n}"
    stones = [e(n) for n in ["duskstone", "polished_duskstone", "duskstone_bricks", "chiseled_duskstone", "abyssal_slate", "abyssal_slate_bricks",
                             "ember_rock", "rimestone", "frost_crystal", "mana_crystal_block", "mana_crystal_ore", "mithril_ore", "sunstone_ore",
                             "mithril_block"]]
    soils = [e(n) for n in ["lumen_grass", "dusk_soil", "twilight_moss", "amber_sand", "pearl_sand", "ash_block"]]
    logs = [e(f"{w}_log") for w in WOODS]
    planks = [e(f"{w}_planks") for w in WOODS]
    leaves = [e(f"{w}_leaves") for w in WOODS]
    saplings = [e(f"{w}_sapling") for w in WOODS]
    flowers = [e(n) for n in ["starbloom", "moonpetal", "emberlily", "frostbell", "mana_blossom"]]
    tag("minecraft/tags/block/mineable/pickaxe", stones)
    tag("minecraft/tags/block/mineable/shovel", soils)
    tag("minecraft/tags/block/mineable/axe", logs + planks + [e("glowcap_stem"), e("blue_glowcap"), e("pink_glowcap")])
    tag("minecraft/tags/block/mineable/hoe", leaves + [e("twilight_moss")])
    tag("minecraft/tags/block/needs_iron_tool", [e("mithril_ore"), e("mithril_block"), e("sunstone_ore")])
    tag("minecraft/tags/block/needs_stone_tool", [e("mana_crystal_ore")])
    tag("minecraft/tags/block/dirt", soils)
    tag("minecraft/tags/block/valid_spawn", [e("lumen_grass"), e("twilight_moss"), e("amber_sand"), e("pearl_sand"), e("ash_block"), e("rimestone")])
    tag("minecraft/tags/block/animals_spawnable_on", [e("lumen_grass"), e("twilight_moss"), e("amber_sand")])
    tag("minecraft/tags/block/logs", logs)
    tag("minecraft/tags/block/logs_that_burn", logs)
    tag("minecraft/tags/block/planks", planks)
    tag("minecraft/tags/block/leaves", leaves)
    tag("minecraft/tags/block/saplings", saplings)
    tag("minecraft/tags/block/small_flowers", flowers)
    tag("minecraft/tags/block/flowers", flowers)
    tag("minecraft/tags/block/base_stone_overworld", [e("duskstone"), e("abyssal_slate"), e("rimestone"), e("ember_rock")])
    tag("minecraft/tags/block/stone_ore_replaceables", [e("duskstone"), e("rimestone"), e("ember_rock")])
    tag("minecraft/tags/block/deepslate_ore_replaceables", [e("abyssal_slate")])
    tag("minecraft/tags/block/overworld_carver_replaceables", [e("duskstone"), e("abyssal_slate"), e("rimestone"), e("ember_rock")] + soils)
    tag("minecraft/tags/block/sand", [e("amber_sand"), e("pearl_sand")])
    tag("minecraft/tags/block/wither_immune", [e("arcane_core")])
    tag("minecraft/tags/block/dragon_immune", [e("arcane_core")])
    tag(f"{M}/tags/block/ore_replaceables", [e("duskstone"), e("abyssal_slate"), e("rimestone"), e("ember_rock")])
    tag("minecraft/tags/item/logs", logs)
    tag("minecraft/tags/item/logs_that_burn", logs)
    tag("minecraft/tags/item/planks", planks)
    tag("minecraft/tags/item/leaves", leaves)
    tag("minecraft/tags/item/saplings", saplings)
    tag("minecraft/tags/item/small_flowers", flowers)
    tag("minecraft/tags/item/stone_tool_materials", [e("duskstone")])
    tag("minecraft/tags/item/stone_crafting_materials", [e("duskstone")])
    tag("minecraft/tags/item/wooden_tool_materials", planks)
    tag(f"{M}/tags/item/mithril_tool_materials", [e("mithril_ingot")])
    tag("minecraft/tags/item/axes", [e("mithril_axe")])
    tag("minecraft/tags/item/swords", [e("mithril_sword")])
    tag("minecraft/tags/item/pickaxes", [e("mithril_pickaxe")])
    tag("minecraft/tags/item/shovels", [e("mithril_shovel")])
    tag("minecraft/tags/item/hoes", [e("mithril_hoe")])
    tag("minecraft/tags/item/head_armor", [e("mithril_helmet")])
    tag("minecraft/tags/item/chest_armor", [e("mithril_chestplate")])
    tag("minecraft/tags/item/leg_armor", [e("mithril_leggings")])
    tag("minecraft/tags/item/foot_armor", [e("mithril_boots")])
    tag("minecraft/tags/item/trimmable_armor", [e(f"mithril_{p}") for p in ARMOR])
    tag("minecraft/tags/item/cow_food", [e("moonberries")])
    tag("minecraft/tags/entity_type/freeze_immune_entity_types", [e("frost_wraith"), e("crystal_golem")])


# ================================================================ world generation

def simple_state(name, props=None):
    state = {"Name": name}
    if props:
        state["Properties"] = props
    return {"type": "minecraft:simple_state_provider", "state": state}


LEAF = {"distance": "7", "persistent": "false", "waterlogged": "false"}


def configured(name, obj):
    write(d(M, "worldgen", "configured_feature", name + ".json"), obj)


def placed(name, feature, placement):
    write(d(M, "worldgen", "placed_feature", name + ".json"), {"feature": feature, "placement": placement})


def tree(name, wood, trunk, foliage, size):
    configured(name, {"type": "minecraft:tree", "config": {
        "decorators": [], "dirt_provider": simple_state(f"{M}:dusk_soil"), "force_dirt": False, "ignore_vines": True,
        "foliage_placer": foliage, "foliage_provider": simple_state(f"{M}:{wood}_leaves", LEAF),
        "minimum_size": size, "trunk_placer": trunk, "trunk_provider": simple_state(f"{M}:{wood}_log", {"axis": "y"})}})


def tree_placement(count, sapling):
    return [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
            {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0}, {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
            {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive",
                                                                         "state": {"Name": f"{M}:{sapling}", "Properties": {"stage": "0"}}}},
            {"type": "minecraft:biome"}]


def weighted(*pairs):
    return {"type": "minecraft:weighted_list", "distribution": [{"data": v, "weight": w} for v, w in pairs]}


def patch(name, entries, tries, rarity=None, count=None, heightmap="MOTION_BLOCKING"):
    provider = simple_state(entries[0][0]) if len(entries) == 1 else {
        "type": "minecraft:weighted_state_provider", "entries": [{"data": {"Name": b}, "weight": w} for b, w in entries]}
    configured(name, {"type": "minecraft:random_patch", "config": {"tries": tries, "xz_spread": 7, "y_spread": 3, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": provider}},
        "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
            {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            {"type": "minecraft:matching_block_tag", "offset": [0, -1, 0], "tag": "minecraft:dirt"}]}}]}}})
    placement = []
    if rarity:
        placement.append({"type": "minecraft:rarity_filter", "chance": rarity})
    if count:
        placement.append({"type": "minecraft:count", "count": count})
    placement += [{"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": heightmap}, {"type": "minecraft:biome"}]
    placed(name, f"{M}:{name}", placement)


def ore(name, block, size, count, bottom, top, shape="trapezoid", discard=0.0):
    configured(name, {"type": "minecraft:ore", "config": {"discard_chance_on_air_exposure": discard, "size": size, "targets": [
        {"state": {"Name": f"{M}:{block}"}, "target": {"predicate_type": "minecraft:tag_match", "tag": f"{M}:ore_replaceables"}}]}})
    placed(name, f"{M}:{name}", [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
                                 {"type": "minecraft:height_range", "height": {"type": f"minecraft:{shape}",
                                                                               "min_inclusive": bottom, "max_inclusive": top}},
                                 {"type": "minecraft:biome"}])


def features():
    tree("silverwood_tree", "silverwood", {"type": "minecraft:straight_trunk_placer", "base_height": 7, "height_rand_a": 3, "height_rand_b": 2},
         {"type": "minecraft:spruce_foliage_placer", "offset": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 2},
          "radius": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 3},
          "trunk_height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2}},
         {"type": "minecraft:two_layers_feature_size", "limit": 2, "lower_size": 0, "upper_size": 2})
    tree("great_silverwood", "silverwood", {"type": "minecraft:fancy_trunk_placer", "base_height": 8, "height_rand_a": 12, "height_rand_b": 0},
         {"type": "minecraft:fancy_foliage_placer", "height": 4, "offset": 4, "radius": 2},
         {"type": "minecraft:two_layers_feature_size", "limit": 0, "lower_size": 0, "min_clipped_height": 4, "upper_size": 0})
    tree("duskwood_tree", "duskwood", {"type": "minecraft:dark_oak_trunk_placer", "base_height": 8, "height_rand_a": 3, "height_rand_b": 2},
         {"type": "minecraft:dark_oak_foliage_placer", "offset": 0, "radius": 0},
         {"type": "minecraft:three_layers_feature_size", "limit": 1, "lower_size": 0, "middle_size": 1, "upper_limit": 1, "upper_size": 2})
    tree("sunwood_tree", "sunwood", {"type": "minecraft:forking_trunk_placer", "base_height": 6, "height_rand_a": 3, "height_rand_b": 2},
         {"type": "minecraft:acacia_foliage_placer", "offset": 0, "radius": 2},
         {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 2})
    placed("crystal_forest_trees", f"{M}:silverwood_tree", tree_placement(weighted((6, 3), (9, 1)), "silverwood_sapling"))
    placed("crystal_forest_great_trees", f"{M}:great_silverwood", tree_placement(weighted((0, 2), (1, 1)), "silverwood_sapling"))
    placed("starfall_trees", f"{M}:silverwood_tree", tree_placement(weighted((0, 6), (1, 1)), "silverwood_sapling"))
    placed("sky_isle_trees", f"{M}:great_silverwood", tree_placement(weighted((0, 2), (1, 1)), "silverwood_sapling"))
    placed("whispering_woods_trees", f"{M}:duskwood_tree", tree_placement(9, "duskwood_sapling"))
    placed("glowshroom_trees", f"{M}:duskwood_tree", tree_placement(weighted((0, 2), (1, 1)), "duskwood_sapling"))
    placed("amber_savanna_trees", f"{M}:sunwood_tree", tree_placement(weighted((1, 3), (2, 1)), "sunwood_sapling"))

    configured("giant_glowcap", {"type": f"{M}:giant_glowcap", "config": {}})
    for name, count in [("giant_glowcaps", 3), ("giant_glowcaps_rare", weighted((0, 8), (1, 1)))]:
        placed(name, f"{M}:giant_glowcap", [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
                                            {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
                                            {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"}, {"type": "minecraft:biome"}])
    configured("giant_glowcap_cave", {"type": f"{M}:giant_glowcap", "config": {}})
    placed("glimmer_cave_glowcaps", f"{M}:giant_glowcap_cave", [
        {"type": "minecraft:count", "count": 8}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 10}, "max_inclusive": {"absolute": 40}}},
        {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 12,
         "target_condition": {"type": "minecraft:matching_block_tag", "tag": "minecraft:base_stone_overworld"},
         "allowed_search_condition": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
        {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": 1}, {"type": "minecraft:biome"}])
    for spike, block in [("mana_spike", "mana_spike"), ("frost_spike", "frost_spike")]:
        configured(spike, {"type": f"{M}:{block}", "config": {}})
    for name, feat, rarity in [("crystal_forest_spikes", "mana_spike", 3), ("sky_isle_spikes", "mana_spike", 6), ("frost_peak_spikes", "frost_spike", 2),
                               ("starfall_spikes", "mana_spike", 24)]:
        placed(name, f"{M}:{feat}", [{"type": "minecraft:rarity_filter", "chance": rarity}, {"type": "minecraft:in_square"},
                                     {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}, {"type": "minecraft:biome"}])
    configured("glimmer_crystals", {"type": "minecraft:ore", "config": {"discard_chance_on_air_exposure": 0.0, "size": 14, "targets": [
        {"state": {"Name": f"{M}:mana_crystal_block"}, "target": {"predicate_type": "minecraft:tag_match", "tag": f"{M}:ore_replaceables"}}]}})
    placed("glimmer_crystals", f"{M}:glimmer_crystals", [{"type": "minecraft:count", "count": 10}, {"type": "minecraft:in_square"},
                                                          {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform",
                                                                                                        "min_inclusive": {"above_bottom": 0},
                                                                                                        "max_inclusive": {"absolute": 50}}},
                                                          {"type": "minecraft:biome"}])

    patch("starfall_flowers", [(f"{M}:starbloom", 3), (f"{M}:moonpetal", 2), (f"{M}:mana_blossom", 1)], 48, count=4)
    patch("crystal_flowers", [(f"{M}:moonpetal", 3), (f"{M}:starbloom", 1), (f"{M}:frostbell", 1)], 32, count=2)
    patch("whisperferns", [(f"{M}:whisperfern", 1)], 64, count=6)
    patch("whisperferns_sparse", [(f"{M}:whisperfern", 1)], 32, count=2)
    patch("glowcap_patches", [(f"{M}:glowcap", 1)], 24, count=4)
    patch("emberlilies", [(f"{M}:emberlily", 1)], 24, count=2)
    patch("amber_flowers", [(f"{M}:emberlily", 1), (f"{M}:starbloom", 2)], 24, count=2)
    patch("frostbells", [(f"{M}:frostbell", 1)], 24, count=2)
    patch("mana_blossoms", [(f"{M}:mana_blossom", 1)], 16, rarity=4)

    ore("ore_mana_crystal", "mana_crystal_ore", 6, 10, {"above_bottom": 0}, {"absolute": 96}, "uniform", 0.0)
    ore("ore_mana_crystal_extra", "mana_crystal_ore", 9, 6, {"absolute": -64}, {"absolute": 20}, "trapezoid", 0.0)
    ore("ore_mithril", "mithril_ore", 5, 7, {"above_bottom": 0}, {"absolute": 40}, "trapezoid", 0.0)
    ore("ore_sunstone", "sunstone_ore", 4, 6, {"absolute": 0}, {"absolute": 160}, "uniform", 0.0)


VANILLA_ORES = ["minecraft:ore_coal_upper", "minecraft:ore_coal_lower", "minecraft:ore_iron_upper", "minecraft:ore_iron_middle",
                "minecraft:ore_iron_small", "minecraft:ore_gold", "minecraft:ore_gold_lower", "minecraft:ore_redstone",
                "minecraft:ore_redstone_lower", "minecraft:ore_diamond", "minecraft:ore_diamond_medium", "minecraft:ore_diamond_large",
                "minecraft:ore_diamond_buried", "minecraft:ore_lapis", "minecraft:ore_lapis_buried", "minecraft:ore_copper"]
ELDORIA_ORES = [f"{M}:ore_mana_crystal", f"{M}:ore_mana_crystal_extra", f"{M}:ore_mithril", f"{M}:ore_sunstone"]


VEG_ORDER = ["crystal_forest_trees", "crystal_forest_great_trees", "starfall_trees", "sky_isle_trees", "whispering_woods_trees",
             "glowshroom_trees", "amber_savanna_trees", "giant_glowcaps", "giant_glowcaps_rare", "glimmer_cave_glowcaps",
             "starfall_flowers", "crystal_flowers", "amber_flowers", "emberlilies", "frostbells", "mana_blossoms",
             "whisperferns", "whisperferns_sparse", "glowcap_patches"]


def spawn(entity, weight, lo, hi):
    return {"type": entity, "weight": weight, "minCount": lo, "maxCount": hi}


def biome(name, title, *, temp, downfall, rain, sky, fog, water, water_fog, particles, music, veg=(), modify=(), spikes=(), spawners=None,
          ores=True, freeze=False, carvers=True):
    attributes = {"minecraft:visual/sky_color": sky, "minecraft:visual/fog_color": fog, "minecraft:visual/water_fog_color": water_fog,
                  "minecraft:audio/background_music": {"default": {"sound": f"{M}:music.{music}", "min_delay": 3000, "max_delay": 9000}}}
    if particles:
        attributes["minecraft:visual/ambient_particles"] = [{"particle": {"type": f"minecraft:{p}"}, "probability": prob} for p, prob in particles]
    steps = [[] for _ in range(11)]
    steps[1] = ["minecraft:lake_lava_underground"]
    steps[2] = list(spikes)
    steps[3] = ["minecraft:monster_room", "minecraft:monster_room_deep"]
    steps[6] = (VANILLA_ORES + ELDORIA_ORES) if ores else []
    steps[8] = ["minecraft:spring_water"]
    # Features shared by several biomes must come in the same order everywhere.
    steps[9] = sorted(veg, key=lambda f: VEG_ORDER.index(f.split(":")[1]))
    steps[10] = ["minecraft:freeze_top_layer"] if freeze else []
    write(d(M, "worldgen", "biome", name + ".json"), {
        "has_precipitation": rain, "temperature": temp, "downfall": downfall, "attributes": attributes,
        "effects": {"water_color": water, "grass_color": "#3fb8a0", "foliage_color": "#3fb8a0"},
        "spawners": spawners or {}, "spawn_costs": {},
        "carvers": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"] if carvers else [],
        "features": steps})
    LANG[f"biome.{M}.{name}"] = title


def biomes():
    shades = spawn(f"{M}:shade", 80, 1, 2)
    night = {"monster": [shades]}
    biome("starfall_plains", "Starfall Plains", temp=0.7, downfall=0.5, rain=True, sky="#8f7dff", fog="#b9a8f0", water="#4fd6c8",
          water_fog="#1c5a60", particles=[("firefly", 0.006)], music="dawn",
          veg=[f"{M}:starfall_trees", f"{M}:starfall_flowers", f"{M}:whisperferns_sparse", f"{M}:mana_blossoms"], spikes=[f"{M}:starfall_spikes"],
          spawners={"creature": [spawn(f"{M}:mossback", 10, 2, 4)], **night})
    biome("crystal_forest", "Crystal Forest", temp=0.5, downfall=0.6, rain=True, sky="#7fc8ff", fog="#a6d4ea", water="#7df9ff",
          water_fog="#2a7a8a", particles=[("end_rod", 0.004)], music="dawn",
          veg=[f"{M}:crystal_forest_trees", f"{M}:crystal_forest_great_trees", f"{M}:crystal_flowers", f"{M}:whisperferns_sparse"],
          spikes=[f"{M}:crystal_forest_spikes"],
          spawners={"creature": [spawn(f"{M}:crystal_golem", 2, 1, 1), spawn(f"{M}:mossback", 6, 2, 3)], **night})
    biome("glowshroom_jungle", "Glowshroom Jungle", temp=0.9, downfall=0.9, rain=True, sky="#5a4bd6", fog="#4a3a9a", water="#2fd6ff",
          water_fog="#103a6a", particles=[("spore_blossom_air", 0.012)], music="deep",
          veg=[f"{M}:giant_glowcaps", f"{M}:glowshroom_trees", f"{M}:glowcap_patches", f"{M}:whisperferns"],
          spawners={"creature": [spawn(f"{M}:mossback", 12, 2, 4)], **night})
    biome("whispering_woods", "Whispering Woods", temp=0.4, downfall=0.8, rain=True, sky="#4b2f6e", fog="#2a1a40", water="#5a3a8a",
          water_fog="#1a0f2e", particles=[("ash", 0.02), ("soul", 0.0008)], music="dusk",
          veg=[f"{M}:whispering_woods_trees", f"{M}:whisperferns", f"{M}:giant_glowcaps_rare", f"{M}:glowcap_patches"],
          spawners={"monster": [spawn(f"{M}:shade", 120, 1, 3)]})
    biome("amber_savanna", "Amber Savanna", temp=1.2, downfall=0.1, rain=False, sky="#ffb36b", fog="#f0c290", water="#3fc9a8",
          water_fog="#1a5a4a", particles=[("wax_on", 0.002), ("firefly", 0.002)], music="embers",
          veg=[f"{M}:amber_savanna_trees", f"{M}:amber_flowers", f"{M}:whisperferns_sparse"],
          spawners={"creature": [spawn(f"{M}:mossback", 10, 2, 5)], **night})
    biome("ashen_wastes", "Ashen Wastes", temp=2.0, downfall=0.0, rain=False, sky="#4a1c14", fog="#6b2a1a", water="#ff6a3d",
          water_fog="#4a1206", particles=[("white_ash", 0.06), ("small_flame", 0.002)], music="embers",
          veg=[f"{M}:emberlilies"],
          spawners={"monster": [spawn(f"{M}:ember_imp", 25, 1, 1), spawn(f"{M}:shade", 40, 1, 1)]})
    biome("frostfire_peaks", "Frostfire Peaks", temp=-0.6, downfall=0.6, rain=True, sky="#8fb8e8", fog="#b8cde6", water="#9fd8ff",
          water_fog="#3a6a8a", particles=[("snowflake", 0.012)], music="dusk", freeze=True,
          veg=[f"{M}:frostbells"], spikes=[f"{M}:frost_peak_spikes"],
          spawners={"monster": [spawn(f"{M}:frost_wraith", 100, 1, 3), spawn(f"{M}:shade", 20, 1, 1)]})
    biome("sky_isles", "Sky Isles", temp=0.6, downfall=0.3, rain=False, sky="#a898ff", fog="#c4b6f2", water="#9ff0ff", water_fog="#4a8aaa",
          particles=[("end_rod", 0.006), ("firefly", 0.003)], music="dawn",
          veg=[f"{M}:sky_isle_trees", f"{M}:starfall_flowers", f"{M}:mana_blossoms"], spikes=[f"{M}:sky_isle_spikes"],
          spawners={"creature": [spawn(f"{M}:crystal_golem", 3, 1, 1), spawn(f"{M}:mossback", 6, 2, 3)]}, carvers=False)
    biome("sunken_lagoon", "Sunken Lagoon", temp=0.8, downfall=0.6, rain=True, sky="#6fe0ff", fog="#9fe0ea", water="#29e0c8",
          water_fog="#0f6a70", particles=[], music="dawn",
          spawners={"water_creature": [spawn("minecraft:glow_squid", 6, 1, 3), spawn("minecraft:dolphin", 2, 1, 2)],
                    "water_ambient": [spawn("minecraft:tropical_fish", 25, 8, 8)]})
    biome("abyssal_sea", "Abyssal Sea", temp=0.5, downfall=0.6, rain=True, sky="#3a3a8f", fog="#20204a", water="#2a2a9f", water_fog="#0a0a2a",
          particles=[], music="deep",
          spawners={"water_creature": [spawn("minecraft:glow_squid", 10, 1, 4)], "monster": [spawn("minecraft:drowned", 5, 1, 1)]})
    biome("glimmer_caverns", "Glimmer Caverns", temp=0.6, downfall=0.6, rain=False, sky="#5a4bd6", fog="#2a1f5a", water="#2fd6ff",
          water_fog="#103a6a", particles=[("glow", 0.01)], music="deep",
          veg=[f"{M}:glimmer_cave_glowcaps", f"{M}:glowcap_patches"],
          spawners={"axolotls": [spawn("minecraft:axolotl", 10, 4, 6)], "monster": [spawn(f"{M}:shade", 50, 1, 2)]})
    # The caverns also get crystal veins.
    path = d(M, "worldgen", "biome", "glimmer_caverns.json")
    data = json.loads(path.read_text())
    data["features"][7] = [f"{M}:glimmer_crystals"]
    write(path, data)


FULL = [-2.0, 2.0]


def climate_points():
    """Multi-noise parameter boxes: sky isles high above the ground, the caverns deep under wet land, the rest by climate."""
    land = [(-0.16, 2.0)]
    entries = []

    def box(biome_name, temperature=FULL, humidity=FULL, continentalness=FULL, erosion=FULL, weirdness=FULL, depth=FULL):
        entries.append({"biome": f"{M}:{biome_name}", "parameters": {
            "temperature": temperature, "humidity": humidity, "continentalness": continentalness, "erosion": erosion,
            "weirdness": weirdness, "depth": depth, "offset": 0.0}})

    surface = [-0.55, 0.3]
    deep = [0.3, 2.0]
    regions = [
        ("abyssal_sea", dict(continentalness=[-2.0, -0.45])),
        ("sunken_lagoon", dict(continentalness=[-0.45, -0.16])),
        ("frostfire_peaks", dict(continentalness=land[0], temperature=[-2.0, -0.4])),
        ("ashen_wastes", dict(continentalness=land[0], temperature=[0.5, 2.0], humidity=[-2.0, -0.1])),
        ("amber_savanna", dict(continentalness=land[0], temperature=[0.5, 2.0], humidity=[-0.1, 2.0])),
        ("starfall_plains", dict(continentalness=land[0], temperature=[-0.4, 0.5], humidity=[-2.0, -0.2])),
        ("crystal_forest", dict(continentalness=land[0], temperature=[-0.4, 0.5], humidity=[-0.2, 0.25])),
        ("glowshroom_jungle", dict(continentalness=land[0], temperature=[-0.4, 0.5], humidity=[0.25, 2.0], weirdness=[0.0, 2.0])),
        ("whispering_woods", dict(continentalness=land[0], temperature=[-0.4, 0.5], humidity=[0.25, 2.0], weirdness=[-2.0, 0.0])),
    ]
    for name, params in regions:
        box(name, depth=surface, **params)
        # Underground keeps the surface biome, except where the Glimmer Caverns are (humid ground).
        hum = params.get("humidity", FULL)
        if hum[0] < 0.3:
            box(name, depth=deep, **{**params, "humidity": [hum[0], min(hum[1], 0.3)]})
    box("glimmer_caverns", humidity=[0.3, 2.0], continentalness=[-0.16, 2.0], depth=deep)
    box("abyssal_sea", humidity=[0.3, 2.0], continentalness=[-2.0, -0.16], depth=deep)
    box("sky_isles", depth=[-2.0, -0.55])
    return entries


def block_rule(name):
    return {"type": "minecraft:block", "result_state": {"Name": name}}


def cond(if_true, then):
    return {"type": "minecraft:condition", "if_true": if_true, "then_run": then}


def seq(*rules):
    return {"type": "minecraft:sequence", "sequence": list(rules)}


def biome_is(*names):
    return {"type": "minecraft:biome", "biome_is": [f"{M}:{n}" for n in names]}


def floor(add_surface_depth=False):
    return {"type": "minecraft:stone_depth", "offset": 0, "add_surface_depth": add_surface_depth, "secondary_depth_range": 0, "surface_type": "floor"}


def noise_patch(threshold, then):
    return cond({"type": "minecraft:noise_threshold", "noise": "minecraft:surface", "min_threshold": threshold, "max_threshold": 1.0e9}, then)


def surface_rule():
    e = lambda n: f"{M}:{n}"
    above_water = {"type": "minecraft:water", "offset": -1, "surface_depth_multiplier": 0, "add_stone_depth": False}
    beach = {"type": "minecraft:not", "invert": {"type": "minecraft:y_above", "anchor": {"absolute": 65}, "surface_depth_multiplier": 0,
                                                 "add_stone_depth": False}}
    top = seq(
        cond(biome_is("ashen_wastes"), seq(noise_patch(0.2, block_rule(e("ember_rock"))), block_rule(e("ash_block")))),
        cond(biome_is("frostfire_peaks"), block_rule(e("rimestone"))),
        cond(biome_is("sunken_lagoon", "abyssal_sea"), block_rule(e("pearl_sand"))),
        cond(beach, block_rule(e("pearl_sand"))),
        cond(biome_is("amber_savanna"), seq(noise_patch(0.05, block_rule(e("amber_sand"))), block_rule(e("lumen_grass")))),
        cond(biome_is("glowshroom_jungle"), block_rule(e("twilight_moss"))),
        cond(biome_is("whispering_woods"), seq(noise_patch(-0.1, block_rule(e("twilight_moss"))), block_rule(e("lumen_grass")))),
        block_rule(e("lumen_grass")),
    )
    under_water = seq(
        cond(biome_is("abyssal_sea"), block_rule(e("abyssal_slate"))),
        cond(biome_is("ashen_wastes"), block_rule(e("ash_block"))),
        block_rule(e("pearl_sand")),
    )
    under = seq(
        cond(biome_is("ashen_wastes"), block_rule(e("ash_block"))),
        cond(biome_is("frostfire_peaks"), block_rule(e("rimestone"))),
        cond(biome_is("sunken_lagoon", "abyssal_sea"), block_rule(e("pearl_sand"))),
        cond(biome_is("amber_savanna"), seq(noise_patch(0.05, block_rule(e("amber_sand"))), block_rule(e("dusk_soil")))),
        block_rule(e("dusk_soil")),
    )
    return seq(
        cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
              "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, block_rule("minecraft:bedrock")),
        cond({"type": "minecraft:above_preliminary_surface"}, seq(
            cond(floor(), seq(cond(above_water, top), under_water)),
            cond(floor(True), under),
        )),
        cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:deepslate",
              "true_at_and_below": {"absolute": 0}, "false_at_and_above": {"absolute": 8}}, block_rule(e("abyssal_slate"))),
    )


def terrain():
    vanilla = json.loads((VANILLA / "worldgen" / "noise_settings" / "overworld.json").read_text())
    settings = copy.deepcopy(vanilla)
    settings["default_block"] = {"Name": f"{M}:duskstone"}
    settings["ore_veins_enabled"] = False
    settings["surface_rule"] = surface_rule()
    # New players start somewhere calm: the temperate, not too humid land of the Starfall Plains and Crystal Forest.
    settings["spawn_target"] = [{"temperature": [-0.35, 0.45], "humidity": [-1.0, 0.2], "continentalness": [-0.11, 1.0], "erosion": [-1.0, 1.0],
                                 "weirdness": w, "depth": 0.0, "offset": 0.0} for w in ([-1.0, -0.16], [0.16, 1.0])]
    # Sky islands: a band of 3D noise between y 150 and 250, thickest around y 190 to 215, added on top of the
    # vanilla terrain shape.
    envelope = {"type": "minecraft:min",
                "argument1": {"type": "minecraft:y_clamped_gradient", "from_y": 150, "to_y": 192, "from_value": -1.6, "to_value": 0.0},
                "argument2": {"type": "minecraft:y_clamped_gradient", "from_y": 212, "to_y": 250, "from_value": 0.0, "to_value": -1.6}}
    islands = {"type": "minecraft:interpolated", "argument": {"type": "minecraft:add", "argument1": -0.42, "argument2": {
        "type": "minecraft:add", "argument1": envelope, "argument2": {"type": "minecraft:mul", "argument1": 1.5, "argument2": {
            "type": "minecraft:noise", "noise": f"{M}:sky_islands", "xz_scale": 1.0, "y_scale": 2.2}}}}}
    router = settings["noise_router"]
    router["final_density"] = {"type": "minecraft:max", "argument1": router["final_density"], "argument2": islands}
    write(d(M, "worldgen", "noise_settings", "eldoria.json"), settings)
    write(d(M, "worldgen", "noise", "sky_islands.json"), {"firstOctave": -7, "amplitudes": [1.0, 1.0, 0.6, 0.3]})

    preset = json.loads((VANILLA / "worldgen" / "world_preset" / "normal.json").read_text())
    preset["dimensions"]["minecraft:overworld"] = {"type": "minecraft:overworld", "generator": {
        "type": "minecraft:noise", "settings": f"{M}:eldoria",
        "biome_source": {"type": "minecraft:multi_noise", "biomes": climate_points()}}}
    # Every new world is an Eldoria world: the default preset is replaced, and also offered under its own name.
    write(d("minecraft", "worldgen", "world_preset", "normal.json"), preset)
    write(d(M, "worldgen", "world_preset", "eldoria.json"), preset)
    LANG["generator.eldoria.eldoria"] = "Eldoria"
    # Vanilla text is replaced from the mod's own minecraft language file: it loads after the vanilla one.
    write(ASSETS / "minecraft" / "lang" / "en_us.json", {"generator.minecraft.normal": "Eldoria"})

    # The wizard towers.
    tag(f"{M}/tags/worldgen/biome/has_structure/wizard_tower", [f"{M}:{b}" for b in [
        "starfall_plains", "crystal_forest", "glowshroom_jungle", "whispering_woods", "amber_savanna", "ashen_wastes", "frostfire_peaks"]])
    write(d(M, "worldgen", "structure", "wizard_tower.json"), {
        "type": f"{M}:wizard_tower", "biomes": f"#{M}:has_structure/wizard_tower", "step": "surface_structures",
        "terrain_adaptation": "beard_thin", "spawn_overrides": {}})
    write(d(M, "worldgen", "structure_set", "wizard_tower.json"), {
        "structures": [{"structure": f"{M}:wizard_tower", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 34, "separation": 12, "salt": 77441293}})


# ================================================================ sky, light, clouds, music

def atmosphere():
    dim = json.loads((VANILLA / "dimension_type" / "overworld.json").read_text())
    attrs = dim["attributes"]
    attrs["minecraft:visual/sky_color"] = "#8f7dff"
    attrs["minecraft:visual/fog_color"] = "#b9a8f0"
    attrs["minecraft:visual/cloud_color"] = "#e6ffd9f7"
    attrs["minecraft:visual/cloud_height"] = 262.33
    attrs["minecraft:audio/background_music"] = {
        "creative": {"sound": f"{M}:music.dawn", "min_delay": 3000, "max_delay": 9000},
        "default": {"sound": f"{M}:music.dawn", "min_delay": 3000, "max_delay": 9000}}
    write(d("minecraft", "dimension_type", "overworld.json"), dim)

    day = json.loads((VANILLA / "timeline" / "day.json").read_text())
    tracks = day["tracks"]

    def recolor(track, mapping):
        for kf in tracks[track]["keyframes"]:
            if isinstance(kf["value"], str) and kf["value"] in mapping:
                kf["value"] = mapping[kf["value"]]
    # Daylight is faintly lavender, nights are deep violet instead of blue, and night fog and clouds are purple.
    recolor("minecraft:visual/sky_light_color", {"#ffffff": "#fff2ff", "#7a7aff": "#9a5cff"})
    recolor("minecraft:visual/fog_color", {"#0f0f16": "#1a0d2e"})
    recolor("minecraft:visual/sky_color", {"#000000": "#1c1048"})
    for kf in tracks["minecraft:visual/cloud_color"]["keyframes"]:
        if kf["value"] != -1:
            kf["value"] = -10863476  # 0xFF5A3C8C: purple clouds at night
    # Brighter stars.
    for kf in tracks["minecraft:visual/star_brightness"]["keyframes"]:
        kf["value"] = min(1.0, round(kf["value"] * 1.8, 3))
    # Sunrise and sunset glow pink and violet instead of orange.
    for kf in tracks["minecraft:visual/sunrise_sunset_color"]["keyframes"]:
        v = kf["value"]
        alpha = v[1:3]
        kf["value"] = "#" + alpha + "ff5fd2"
    # Nights are a little brighter, lit by the big moon.
    for kf in tracks["minecraft:visual/sky_light_factor"]["keyframes"]:
        if kf["value"] < 1.0:
            kf["value"] = 0.34
    write(d("minecraft", "timeline", "day.json"), day)

    write(a("sounds.json"), {f"music.{m}": {"category": "music", "sounds": [{"name": f"{M}:music/{m}", "stream": True}]}
                             for m in ["dawn", "dusk", "embers", "deep"]})
    for m in ["dawn", "dusk", "embers", "deep"]:
        LANG[f"sound.{M}.music.{m}"] = f"Eldoria music: {m}"


def main():
    for folder in [DATA / M, DATA / "minecraft", ASSETS / M / "blockstates", ASSETS / M / "models", ASSETS / M / "items", ASSETS / M / "lang",
                   ASSETS / M / "equipment"]:
        if folder.exists():
            shutil.rmtree(folder)
    blocks()
    items()
    loot()
    recipes()
    tags()
    features()
    biomes()
    terrain()
    atmosphere()
    write(a("lang", "en_us.json"), dict(sorted(LANG.items())))
    print("generated", len(BLOCKS), "blocks")


if __name__ == "__main__":
    main()
