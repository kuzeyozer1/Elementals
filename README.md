# Elementals

A Fabric mod for Minecraft **1.21.1** with five elements (Fire, Wind, Water, Lightning and Earth): element potions, elemental weapons and armor with abilities, five temples with bosses, the Aether and the Lightning Dimension.

Requires Fabric Loader 0.16+ and Fabric API. Build with `./gradlew build` (Java 21); the jar is written to `build/libs/elementals-1.0.0.jar`.

## Elements and the element slot

Drinking an element potion sets your element. An icon slot above the hotbar shows your current element; it is empty until you drink one and keeps the element until you drink a different potion (also through death).

## Abilities

Hold the weapon in your main hand (or wear the full Earth Armor set) and use:

| Command | Effect |
|---|---|
| `/ability weapon1 [activate]` | Ability 1 of the held weapon |
| `/ability weapon2 [activate]` | Ability 2 of the held weapon |
| `/ability weaponpotion [activate]` | Potion ability; needs that element's potion drunk |
| `/ability armor1 [activate]` | Earth Armor ability 1 |
| `/ability armor2 [activate]` | Earth Armor ability 2 |
| `/ability armorpotion [activate]` | Earth Armor potion ability; needs the Earth Potion |

Abilities 1 and 2 have a 20 second cooldown and potion abilities 40 seconds, starting when you use them.

- **Fire Sword**: 12 damage, built-in Fire Aspect II. 1: +2 damage per hit (up to +20) until you get hit. 2: +2 armor durability damage per hit (up to +20) until you get hit. Potion: both, plus Strength III for 1 minute.
- **Wind Mace**: a mace with built-in Density V. 1: launch 25 blocks up with no fall damage. 2: outlines other players, only for you, based on a mace hit from your current fall: red = one-hit kill, green = only damage, black = breaks all their armor, brown = both. Ends when you hit someone with the mace. Potion: launch 30 blocks, ability 2, and +3 damage until your next mace hit.
- **Water Trident**: a normal trident with built-in Loyalty III. 1: your next 3 thrown hits strike lightning for 3.5 hearts. 2: 15 damage for 5 seconds (melee and thrown). Potion: both, plus lightning for 4 hearts on every entity within 20 blocks.
- **Lightning Bow**: needs no arrows, always shoots plain arrows, 2 more damage than a Power V bow. 1: +4 damage for 5 seconds. 2: hits strike lightning for 4 hearts for 10 seconds. Potion: both, plus 5 extra armor durability damage per hit for 7 seconds.
- **Earth Armor**: 5/10/8/5 armor (28 total, 2 more per piece than netherite), netherite toughness and knockback resistance. 1: repairs 25% of each piece's durability. 2: damage heals you instead for 3 seconds. Potion: full heal, 25% repair and 2 extra hearts for 30 seconds.

Your own lightning never hurts you.

## World

- **Elemental Ore**: in the Overworld, the Aether and the Lightning Dimension, as rare as diamond.
- **Temples** (each boss spawns once, when a player comes near, with a boss bar):

  | Temple | Location | Boss | Drop |
  |---|---|---|---|
  | Fire | Nether | Inferno Lord | 1 Block of Fire |
  | Wind | Aether (on its own floating island) | Tempest | 1 Block of Wind |
  | Water | Deep oceans | Leviathan | 1 Block of Water |
  | Lightning | Lightning Dimension | Storm Caller | 1 Block of Lightning |
  | Earth | Overworld land | Behemoth | 3 Blocks of Earth |

- **Temple Compass**: points to the nearest temple in your dimension whose boss is still alive.
- **The Aether**: floating islands (Floating Meadows, Sky Forest, Crystal Peaks) with Cloud Sheep, Sky Gliders and Storm Wisps. Portal: a glowstone frame (like a Nether portal), lit by using a water bucket on it.
- **The Lightning Dimension**: a permanent thunderstorm (the lightning is only for looks) with Storm Plains, Charged Spires and Glass Fields, Sparks and Storm Golems. Portal: lightning hitting the top obsidian of a Nether portal frame, lit or not. A lightning rod on top makes this easy.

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

## Development

`tools/gen_data.py` generates the JSON data and models, and `tools/gen_textures.py` draws the placeholder textures.
`gen_data.py` takes the path of the vanilla `assets/minecraft/models/item` folder, because it copies the bow and compass model overrides.
