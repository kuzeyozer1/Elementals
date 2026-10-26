# Eldoria

A Fabric mod for Minecraft **1.21.11** that turns the game into a fantasy world. Every new world is an Eldoria world: new terrain with floating sky islands, eleven magical biomes, a violet sky with a big moon and pink clouds, mana and spells, new ores and gear, new creatures, wizard towers and Malakar the Archmage. The title screen, menu background, music and splash texts are new too.

Requires Fabric Loader 0.17+ and Fabric API. Build with `./gradlew build` (Java 21); the jar is written to `build/libs/eldoria-1.0.0.jar`.

## The world

Eldoria replaces the default world type (it shows as **World Type: Eldoria** when you create a world). When you create the world, Minecraft warns that it uses experimental settings, as it does for every world with custom world generation: press **Yes**. Stone is replaced by purple **Duskstone**, deepslate by **Abyssal Slate**, and floating **Sky Isles** drift between y 150 and 250 above everything.

| Biome | What it looks like | Creatures |
|---|---|---|
| Starfall Plains | Glowing teal Lumen Grass, silverwood trees, Starblooms and Moonpetals, fireflies | Mossbacks, Shades at night |
| Crystal Forest | Tall silverwood trees, giant mana crystal spikes, glowing flowers | Crystal Golems, Mossbacks |
| Glowshroom Jungle | Giant blue and pink glowing mushrooms up to 26 blocks tall, Twilight Moss, spores in the air | Mossbacks |
| Whispering Woods | A dark duskwood forest under a violet sky, drifting ash | Many Shades |
| Amber Savanna | Orange sunwood trees on amber sand and Lumen Grass, a golden sky | Mossbacks |
| Ashen Wastes | Ash and glowing Ember Rock, a red sky full of falling ash, orange water | Ember Imps |
| Frostfire Peaks | Rimestone mountains, snow and towering frost crystal spikes | Frost Wraiths |
| Sky Isles | Floating islands with great silverwood trees and mana spikes | Crystal Golems, Mossbacks |
| Sunken Lagoon | Teal water over pearl sand | Glow squid, dolphins, tropical fish |
| Abyssal Sea | Deep dark blue ocean over abyssal slate | Glow squid |
| Glimmer Caverns | Caves lit by glowing mushrooms and mana crystal veins | Axolotls, Shades |

The sky is violet by day and deep purple at night with brighter stars, sunrises and sunsets glow pink, clouds are pink and higher, and the sun and the moon are new (the moon is big and lavender). Each biome has its own sky, fog and water colors, floating particles and music.

## Magic

You have **mana** (100, regenerating 2 per second), shown as a blue bar above the hunger bar while you hold a staff or your mana is not full.

- **Apprentice Staff** (crafted: a Mana Shard on a diagonal of two sticks): the first four spells.
- **Archmage Staff** (dropped by Malakar, or crafted from an Apprentice Staff, the Heart of the Archmage and 2 Mithril Ingots): all eight spells.
- **Use** to cast the selected spell, **sneak + use** to switch spells. The selected spell shows above the mana bar.
- **Mana Potion**: restores 50 mana (Glass Bottle + 2 Arcane Dust + Moonberries).

| Spell | Mana | Cooldown | Effect |
|---|---|---|---|
| Arcane Bolt | 6 | 0.4 s | A fast bolt: 6 damage |
| Fireball | 15 | 1.5 s | Explodes in flames: 8 damage around it, sets targets on fire |
| Frost Nova | 20 | 3 s | 5 damage, Slowness III and freezing to everything within 6 blocks |
| Blink | 25 | 2 s | Teleports you up to 18 blocks where you look |
| Mending Light | 30 | 10 s | Heals 8 health and gives Regeneration |
| Chain Lightning | 35 | 4 s | Arcs between up to 5 enemies: 7 damage each |
| Featherwind | 15 | 3 s | Lifts you into the air and lets you float down |
| Spirit Wolves | 50 | 30 s | Summons 3 glowing spirit wolves for 40 seconds |

## Materials and gear

| Ore | Where | Drops |
|---|---|---|
| Mana Crystal Ore | Everywhere underground, glowing | 1-3 Mana Shards |
| Mithril Ore | Deep (below y 40) | Raw Mithril, smelted into Mithril Ingots |
| Sunstone Ore | Up to y 160, glowing | Sunstone Shards (make torches and Chiseled Duskstone) |

Vanilla ores (coal, iron, gold, redstone, lapis, diamond, copper) also generate, inside duskstone.

- **Mithril tools and armor**: between diamond and netherite (tools: 1800 durability, speed 10; armor: 3/8/6/3 with 2.5 toughness).
- **Woods**: Silverwood, Duskwood and Sunwood (logs, planks, leaves, saplings). Their planks also make crafting tables, sticks, chests and wooden tools, and duskstone makes stone tools and furnaces.
- **Food**: Starfruit (from sunwood leaves), Moonberries (from silverwood leaves) and Glowcap Stew.
- **Plants**: Starbloom, Moonpetal, Emberlily, Frostbell, Mana Blossom, Glowcap and Whisperfern, most of them glowing.
- **Blocks**: Duskstone, Polished Duskstone, Duskstone Bricks, Chiseled Duskstone, Abyssal Slate (Bricks), Lumen Grass, Dusk Soil, Twilight Moss, Amber Sand, Pearl Sand, Ash, Ember Rock, Rimestone, Frost Crystal, Mana Crystal Block, Mithril Block and the glowcap blocks.

## Creatures

| Creature | Where | Behavior | Drops |
|---|---|---|---|
| Crystal Golem | Crystal Forest, Sky Isles | Peaceful guardian, fights back hard | Mana Shards |
| Shade | Everywhere at night, Whispering Woods | A tall shadow that teleports; its hits bring Darkness | Arcane Dust, ender pearls |
| Mossback | Grassy biomes | A mossy grazer: milk it, breed it with wheat or Moonberries | Leather, beef, Twilight Moss |
| Ember Imp | Ashen Wastes | A small fire spirit that throws fireballs | Blaze powder, Sunstone |
| Frost Wraith | Frostfire Peaks | An icy archer whose arrows slow; does not burn in the sun | Bones, arrows, Frost Crystal |

## Wizard towers and Malakar the Archmage

Round duskstone towers stand in the land biomes. Inside: a library, an enchanting room, an alchemy room and a treasury with loot chests, joined by a scaffolding shaft (jump to climb, sneak to go down). On the roof is the **Arcane Core**: step near it and **Malakar the Archmage** appears, once per tower.

Malakar has 320 health and a boss bar. He throws shadow bolts and fireballs, summons vexes and evoker fangs, blinks around his roof and freezes anyone who gets close. At half health he calls Shades, attacks faster and arcs chain lightning through everyone nearby. He drops the **Archmage Staff**, the **Heart of the Archmage**, 6 Mithril Ingots and 4 Mana Potions.

## Development

The data and assets are generated by scripts in `tools/`:

- `gen_data.py <vanilla data/minecraft>`: blockstates, models, item definitions, names, loot tables, recipes, tags, all world generation (biomes, terrain, features, structures, world preset), the sky and light changes, and sounds.
- `gen_textures.py <vanilla assets/minecraft/textures>`: block, item, mob, armor and spawn egg textures.
- `gen_look.py`: the sun, the moon phases, the clouds, the title logo and the splash texts.
- `gen_music.py`: the four music tracks (dawn, dusk, embers, deep).

The menu panorama (`assets/minecraft/textures/gui/title/background`) is six 90° screenshots of an Eldoria world.
