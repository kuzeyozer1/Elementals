"""Generates five VexBot PvP kits, one for each element, in kits/.

Run from the repository root: python3 tools/gen_kits.py
The kits use VexBot's kit format (slots 0-8 hotbar, 9-35 inventory, 36-39 boots to helmet, 40 off hand, "ender" for the
ender chest) for Minecraft 1.21.11. The elemental weapons and armor come from kits/elemental_gear.json, which is what
VexBot saves for them (/vexbot createkit): vanilla items with the Elementals tag, name, model and stats.
"""
import copy
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
KITS = ROOT / "kits"
GEAR = json.loads((KITS / "elemental_gear.json").read_text())


def item(item_id, count=1, **components):
    stack = {"id": item_id if ":" in item_id else f"minecraft:{item_id}", "count": count}
    if components:
        stack["components"] = {f"minecraft:{k}": v for k, v in components.items()}
    return stack


def ench(**levels):
    return {f"minecraft:{k}": v for k, v in levels.items()}


def gear(gear_id, name=None, **levels):
    stack = copy.deepcopy(GEAR[gear_id])
    if levels:
        stack["components"]["minecraft:enchantments"] = ench(**levels)
    if name:
        stack["components"]["minecraft:custom_name"] = name
    return stack


def splash(potion, count=1):
    return item("splash_potion", count, potion_contents={"potion": f"minecraft:{potion}"})


def element_potion(element, count=1):
    return item(f"elementals:{element}_potion", count)


TOOL = dict(unbreaking=3, mending=1)
SWORD = dict(sharpness=5, sweeping_edge=3, looting=3, **TOOL)
AXE = dict(sharpness=5, efficiency=5, **TOOL)


def netherite_armor(material, patterns, helmet=None, chest=None, legs=None, boots=None):
    """Netherite armor with Protection IV, trimmed with one material; slots 36-39 (boots to helmet)."""
    base = dict(protection=4, **TOOL)
    pieces = [("boots", dict(feather_falling=4, depth_strider=3), boots), ("leggings", {}, legs),
              ("chestplate", {}, chest), ("helmet", dict(respiration=3, aqua_affinity=1), helmet)]
    armor = {}
    for i, (piece, extra, override) in enumerate(pieces):
        levels = {**base, **extra, **(override or {})}
        armor[str(36 + i)] = item(f"netherite_{piece}", enchantments=ench(**levels),
                                  trim={"material": f"minecraft:{material}", "pattern": f"minecraft:{patterns[i]}"})
    return armor


def shulker(color, name, contents):
    """A shulker box of refills; contents is a list of stacks, one per slot."""
    assert len(contents) <= 27
    return item(f"{color}_shulker_box", container=[{"slot": i, "item": s} for i, s in enumerate(contents)], custom_name=name)


def kit(hotbar, inventory, armor, offhand):
    assert len(hotbar) == 9 and len(inventory) <= 27
    slots = {}
    for i, stack in enumerate(hotbar + inventory):
        if stack:
            slots[str(i)] = stack
    slots.update(armor)
    slots["40"] = offhand
    slots["ender"] = {}
    return slots


def totems(n):
    return [item("totem_of_undying") for _ in range(n)]


def many(stack, n):
    return [copy.deepcopy(stack) for _ in range(n)]


# ---------------------------------------------------------------- the kits

def fire():
    """Inferno: Fire Sword combos, burning everything with lava and fire charges."""
    refill = (totems(8) + many(splash("strong_strength"), 6) + many(splash("long_fire_resistance"), 4) + many(splash("long_swiftness"), 3)
              + [item("lava_bucket"), item("lava_bucket"), item("fire_charge", 64), item("golden_apple", 64), item("experience_bottle", 64),
                 item("ender_pearl", 16)])
    return kit(
        [gear("fire_sword", None, **SWORD), item("netherite_axe", enchantments=ench(**AXE), custom_name="Ember Axe"), item("lava_bucket"),
         item("flint_and_steel", enchantments=ench(**TOOL)), splash("strong_strength"), item("cobweb", 64), item("ender_pearl", 16),
         item("golden_apple", 64), item("totem_of_undying")],
        [item("fire_charge", 64), item("lava_bucket"), item("lava_bucket"), item("water_bucket")] + many(splash("long_fire_resistance"), 3)
        + many(splash("long_swiftness"), 2) + many(splash("strong_strength"), 5) + totems(4)
        + [element_potion("fire", 3), item("experience_bottle", 64), item("ender_pearl", 16), item("golden_apple", 64),
           item("shield", enchantments=ench(**TOOL)), shulker("red", "Fire Refill", refill)] + totems(3),
        netherite_armor("redstone", ["rib", "rib", "rib", "rib"], chest=dict(fire_protection=4, protection=None)),
        item("totem_of_undying"))


def wind():
    """Tempest: Wind Mace smashes from the sky, with wind charges, an elytra and rockets to get up there."""
    refill = (totems(8) + many(splash("strong_strength"), 5) + many(splash("long_slow_falling"), 3) + many(splash("long_swiftness"), 3)
              + [item("wind_charge", 64), item("wind_charge", 64), item("firework_rocket", 64, fireworks={"flight_duration": 3}),
                 item("golden_apple", 64), item("experience_bottle", 64), item("ender_pearl", 16), item("ender_pearl", 16),
                 item("ender_pearl", 16)])
    return kit(
        [gear("wind_mace", None, **TOOL), item("netherite_sword", enchantments=ench(**SWORD)), item("wind_charge", 64),
         item("ender_pearl", 16), splash("strong_strength"), splash("long_swiftness"), item("firework_rocket", 64, fireworks={"flight_duration": 3}),
         item("golden_apple", 64), item("totem_of_undying")],
        [item("elytra", enchantments=ench(**TOOL)), item("wind_charge", 64), item("wind_charge", 64)] + many(splash("long_slow_falling"), 3)
        + many(splash("long_swiftness"), 2) + many(splash("strong_strength"), 4) + totems(5)
        + [element_potion("wind", 3), item("experience_bottle", 64), item("ender_pearl", 16), item("golden_apple", 64),
           item("firework_rocket", 64, fireworks={"flight_duration": 3}), item("shield", enchantments=ench(**TOOL)),
           shulker("white", "Wind Refill", refill)] + totems(3),
        netherite_armor("quartz", ["flow", "flow", "flow", "flow"]),
        item("totem_of_undying"))


def water():
    """Tidal: the Water Trident for throws and lightning, a riptide trident to fly through water, and water everywhere."""
    riptide = item("trident", enchantments=ench(riptide=3, impaling=5, **TOOL), custom_name="Riptide")
    refill = (totems(8) + many(splash("strong_strength"), 5) + many(splash("strong_turtle_master"), 3) + many(splash("long_swiftness"), 3)
              + [item("water_bucket") for _ in range(4)]
              + [item("golden_apple", 64), item("experience_bottle", 64), item("ender_pearl", 16), item("ender_pearl", 16)])
    return kit(
        [gear("water_trident", None, impaling=5, **TOOL), riptide, item("netherite_sword", enchantments=ench(**SWORD)), item("water_bucket"),
         item("water_bucket"), splash("strong_strength"), item("ender_pearl", 16), item("golden_apple", 64), item("totem_of_undying")],
        [item("water_bucket"), item("water_bucket"), item("water_bucket")] + many(splash("long_water_breathing"), 2)
        + many(splash("strong_turtle_master"), 2) + many(splash("long_swiftness"), 2) + many(splash("strong_strength"), 4) + totems(4)
        + [element_potion("water", 3), item("experience_bottle", 64), item("ender_pearl", 16), item("golden_apple", 64),
           item("shield", enchantments=ench(**TOOL)), shulker("blue", "Water Refill", refill)] + totems(3),
        netherite_armor("lapis", ["tide", "tide", "tide", "tide"]),
        item("totem_of_undying"))


def lightning():
    """Stormcaller: the Lightning Bow from range, a fast crossbow and tipped arrows, a sword for when they get close."""
    refill = (totems(8) + many(splash("strong_strength"), 4) + many(splash("long_swiftness"), 4) + many(splash("long_leaping"), 2)
              + [item("tipped_arrow", 64, potion_contents={"potion": "minecraft:strong_harming"}),
                 item("tipped_arrow", 64, potion_contents={"potion": "minecraft:long_slowness"}), item("spectral_arrow", 64),
                 item("arrow", 64), item("arrow", 64), item("golden_apple", 64), item("experience_bottle", 64),
                 item("ender_pearl", 16), item("ender_pearl", 16)])
    return kit(
        [gear("lightning_bow", None, flame=1, punch=1, **TOOL), item("crossbow", enchantments=ench(quick_charge=3, multishot=1, **TOOL)),
         item("netherite_sword", enchantments=ench(**SWORD)), item("tipped_arrow", 64, potion_contents={"potion": "minecraft:strong_harming"}),
         item("spectral_arrow", 64), splash("long_swiftness"), item("ender_pearl", 16), item("golden_apple", 64), item("totem_of_undying")],
        [item("arrow", 64), item("arrow", 64), item("tipped_arrow", 64, potion_contents={"potion": "minecraft:long_slowness"}),
         item("cobweb", 64)] + many(splash("long_swiftness"), 2) + many(splash("long_leaping"), 2) + many(splash("strong_strength"), 4)
        + totems(4) + [element_potion("lightning", 3), item("experience_bottle", 64), item("ender_pearl", 16), item("golden_apple", 64),
                       shulker("yellow", "Lightning Refill", refill)] + totems(3),
        netherite_armor("gold", ["bolt", "bolt", "bolt", "bolt"], chest=dict(projectile_protection=4, protection=None)),
        item("totem_of_undying"))


def earth():
    """Titan: the Earth Armor tank, an axe to break shields, walls of obsidian and cobwebs."""
    armor_levels = dict(protection=4, **TOOL)
    refill = (totems(8) + many(splash("strong_turtle_master"), 4) + many(splash("strong_strength"), 5)
              + [item("obsidian", 64), item("obsidian", 64), item("cobweb", 64), item("cobweb", 64), item("enchanted_golden_apple", 8),
                 item("golden_apple", 64), item("experience_bottle", 64), item("experience_bottle", 64), item("ender_pearl", 16),
                 item("ender_pearl", 16)])
    return kit(
        [item("netherite_axe", enchantments=ench(**AXE), custom_name="Quake"), item("netherite_sword", enchantments=ench(**SWORD)),
         item("cobweb", 64), item("obsidian", 64), item("enchanted_golden_apple", 8), splash("strong_turtle_master"), item("ender_pearl", 16),
         item("golden_apple", 64), item("totem_of_undying")],
        [item("obsidian", 64), item("cobweb", 64)] + many(splash("strong_turtle_master"), 3) + many(splash("strong_strength"), 4)
        + many(splash("long_swiftness"), 2) + totems(5)
        + [element_potion("earth", 3), item("experience_bottle", 64), item("ender_pearl", 16), item("golden_apple", 64),
           item("enchanted_golden_apple", 8), shulker("green", "Earth Refill", refill)] + totems(4),
        {"36": gear("earth_boots", None, feather_falling=4, **armor_levels), "37": gear("earth_leggings", None, blast_protection=4, unbreaking=3, mending=1),
         "38": gear("earth_chestplate", None, **armor_levels), "39": gear("earth_helmet", None, respiration=3, aqua_affinity=1, **armor_levels)},
        item("shield", enchantments=ench(**TOOL)))


KIT_NAMES = {"Inferno": fire, "Tempest": wind, "Tidal": water, "Stormcaller": lightning, "Titan": earth}


def clean(value):
    """Drops enchantments set to None (used to swap Protection for another protection enchantment)."""
    if isinstance(value, dict):
        return {k: clean(v) for k, v in value.items() if v is not None}
    if isinstance(value, list):
        return [clean(v) for v in value]
    return value


def main():
    for name, build in KIT_NAMES.items():
        data = clean(build())
        (KITS / f"{name}.json").write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")
        print(name, len([k for k in data if k != "ender"]), "slots")


if __name__ == "__main__":
    main()
