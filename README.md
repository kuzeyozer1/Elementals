# Elementals

A Fabric mod for Minecraft **1.21.11** with five elements (Fire, Wind, Water, Lightning and Earth): element potions, elemental weapons and armor with abilities, five temples with bosses, the Aether and the Lightning Dimension.

Requires Fabric Loader 0.17+ and Fabric API. Build with `./gradlew build` (Java 21, Gradle 9.2 through the wrapper); the jar is written to `build/libs/elementals-3.7.0.jar`.

The Minecraft 1.21.1 version of the mod is on the `claude/elementals-mod` branch.

## Elements and the element slot

Drinking an element potion sets your element. An icon slot above the hotbar shows your current element; it is empty until you drink one and keeps the element until you drink a different potion (also through death).

## Weapons and armor are vanilla items

The Fire Sword, Wind Mace, Water Trident, Lightning Bow and Earth Armor are real vanilla items (a netherite sword, a mace, a trident, a bow and netherite armor) with their own name, texture and stats, marked as Elementals gear in their custom data. Other mods (for example PvP bots that pick weapons from their kit) see them as a sword, mace, trident, bow and armor. Plain vanilla items stay plain: crafting a normal mace never gives a Wind Mace.

`/give @s elementals:wind_mace` (and the other gear ids), the recipes and gear from older versions still work: those items turn into the vanilla-based gear as soon as they are in a player's inventory, keeping their durability, enchantments and name.

## Books

Both books are vanilla written books.

- **Guide Book** (interactive): every player gets one on their first join. A clickable table of contents, a clickable list of every recipe with its 3x3 crafting grid and what each slot holds (hover a letter to see it), a link back to it at the top of every page, hover tips on boss names and contents entries, and buttons that run the ability commands.
- **PvP Book** (plain text): how to fight with each weapon, the Wind Mace outline colors, counters and tips.

Books from older versions are updated to the current text when they are in a player's inventory.

## Commands

| Command | Who | Effect |
|---|---|---|
| `/elementals ability weapon1 [activate]` | Everyone | Ability 1 of the held weapon |
| `/elementals ability weapon2 [activate]` | Everyone | Ability 2 of the held weapon |
| `/elementals ability weaponpotion [activate]` | Everyone | Potion ability; needs that element's potion drunk |
| `/elementals ability armor1 [activate]` | Everyone | Earth Armor ability 1 |
| `/elementals ability armor2 [activate]` | Everyone | Earth Armor ability 2 |
| `/elementals ability armorpotion [activate]` | Everyone | Earth Armor potion ability; needs the Earth Potion |
| `/elementals drain` | Everyone | Empties your element slot and gives the potion back |
| `/elementals book guide\|pvp` | Everyone | Gives the Guide Book or the PvP Book |
| `/elementals function resetcooldown [player]` | Operators | Sets every cooldown to 0 |
| `/elementals function activatecooldown [player]` | Operators | Starts every cooldown |
| `/elementals function changepotion <element> [player]` | Operators | Sets the element directly |
| `/elementals function giveall [player]` | Operators | Gives every elemental weapon, the Earth Armor and all potions |

Abilities 1 and 2 have a 20 second cooldown and potion abilities 40 seconds, starting when you use them.

- **Fire Sword**: 12 damage, built-in Fire Aspect II. 1: +2 damage per hit (up to +20) until you get hit. 2: +2 armor durability damage per hit (up to +20) until you get hit. Potion: both, plus Strength III for 1 minute.
- **Wind Mace**: a mace with built-in Density V and Wind Burst II. 1: launch 25 blocks up with no fall damage. 2: outlines other players, only for you, based on a mace hit from your current fall: red = one-hit kill, green = only damage, black = breaks all their armor, brown = both (worked out by the server from their exact health, absorption, armor, protection, Resistance and totems). Lasts 30 seconds. Potion: launch 30 blocks, ability 2, and +3 damage until your next mace hit.
- **Water Trident**: a normal trident with built-in Loyalty III. 1: your next 3 thrown hits strike lightning for 3.5 hearts. 2: 15 damage for 5 seconds (melee and thrown). Potion: both, plus lightning for 4 hearts on every entity within 20 blocks.
- **Lightning Bow**: needs no arrows, always shoots plain arrows, 2 more damage than a Power V bow. 1: +4 damage for 5 seconds. 2: hits strike lightning for 4 hearts for 10 seconds. Potion: both, plus 5 extra armor durability damage per hit for 7 seconds.
- **Earth Armor**: 5/10/8/5 armor (28 total, 2 more per piece than netherite), netherite toughness and knockback resistance. 1: repairs 25% of each piece's durability. 2: damage heals you instead for 3 seconds. Potion: full heal, 25% repair and 2 extra hearts for 30 seconds.

Your own lightning never hurts you.

## World

- **Elemental Ore**: in the Overworld (y -64 to 16, most common around y -24, about as common as diamond, and it shows on cave walls), the Aether and the Lightning Dimension.
- **Temples** (each boss spawns once, when a player comes near, with a boss bar). Bosses have 300 health (150 hearts), stay at their temple, heal while nobody fights them, and at half health become enraged: faster attacks and helper mobs.

  | Temple | Location | Boss | Drop |
  |---|---|---|---|
  | Fire | Nether | Inferno Lord | 1 Block of Fire |
  | Wind | Aether (on its own floating island) | Tempest | 1 Block of Wind |
  | Water | Deep oceans | Leviathan | 1 Block of Water |
  | Lightning | Lightning Dimension | Storm Caller | 1 Block of Lightning |
  | Earth | Overworld land | Behemoth | 3 Blocks of Earth |

- **Temple Compass**: points to the nearest temple in your dimension whose boss is still alive.
- **The Aether**: floating islands of Aether Grass, Aether Dirt and Holystone with skyroot trees, Skyblooms and Sky Crystal (Floating Meadows, Sky Forest, Crystal Peaks), with Cloud Sheep, Sky Gliders and Storm Wisps. Portal: a glowstone frame (like a Nether portal), lit by using a water bucket on it.
- **The Lightning Dimension**: a permanent thunderstorm (the lightning is only for looks) of Storm Soil, Storm Stone, Storm Sand, Fulgurite Glass and Charged Stone spires (Storm Plains, Charged Spires, Glass Fields), with Sparks and Storm Golems. Portal: a Nether portal frame (lit or not) lit with Flint and Copper, or struck by lightning on its top obsidian.

## Recipes

| Result | Recipe |
|---|---|
| Elemental Stick | 2 Elemental Ore, stacked vertically |
| Fire Sword / Wind Mace | Block of Fire / Wind above an Elemental Stick |
| Lightning Bow | Elemental Stick surrounded by 8 Lightning Ore |
| Water Trident | Water Bucket surrounded by 8 Water Ore |
| Earth Armor | Vanilla armor shapes with Earth Ore |
| Element potion | Element block surrounded by 8 Elemental Ore |
| Element ore ×9 | 1 element block (and 9 ore back into a block) |
| Temple Compass | 1 Elemental Ore |
| Guide Book | 1 Book + 1 Stick |
| PvP Book | 1 Book + 1 Elemental Ore |
| Flint and Copper (64 uses) | 1 Flint + 1 Copper Ingot |
| Planks, polished stone, bricks | Skyroot Log → 4 planks; 2×2 Holystone/Storm Stone → polished; 2×2 polished → bricks |
| Sky Glass / Fulgurite Glass | 8 Glass around a Sky Crystal / smelt Storm Sand |

## Development

`tools/gen_data.py` generates the JSON data and models, and `tools/gen_textures.py` draws the placeholder textures.
`gen_data.py` takes the paths of the vanilla 1.21.11 `assets/minecraft/models/item` and `data/minecraft/worldgen/noise_settings` folders, because it copies the floating-islands and overworld terrain shapes. `gen_gear_textures.py` draws the weapons, armor icons and worn armor.
