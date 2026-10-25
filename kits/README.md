# Elemantals PvP Kits

Five [VexBot](https://modrinth.com/mod/vexbot) kits for Minecraft 1.21.11, one for each element, built around that element's Elementals weapon. Each kit has its element's potion (3 of them, for after `/elementals drain`) and a shulker box of refills in the element's color.

| Kit | Element | Weapon | Style |
| --- | --- | --- | --- |
| `Inferno` | Fire | Fire Sword (Sharpness V, Sweeping Edge III, Looting III) | Sword combos, lava buckets, fire charges, flint and steel, a shield-breaking Ember Axe, fire resistance; netherite with redstone rib trims |
| `Tempest` | Wind | Wind Mace | Mace smashes from the sky: wind charges, an elytra with rockets, slow falling; netherite with quartz flow trims and Feather Falling IV |
| `Tidal` | Water | Water Trident (Impaling V) | The Water Trident plus a Riptide III trident, water buckets, turtle master and water breathing; netherite with lapis tide trims |
| `Stormcaller` | Lightning | Lightning Bow (Flame, Punch) | Archer: a Quick Charge III multishot crossbow, harming and slowness arrows, spectral arrows, leaping; netherite with gold bolt trims |
| `Titan` | Earth | Earth Armor (Protection IV) | Tank: a Sharpness V axe to break shields, obsidian, cobwebs, enchanted golden apples, turtle master, a shield in the off hand |

Every kit also has totems (one in the off hand), golden apples, ender pearls, strength and swiftness splash potions and bottles o' enchanting. Armor and tools have Unbreaking III and Mending.

## Installing

1. Install Elementals 3.7 (or newer) for 1.21.11 and VexBot.
2. Copy the five `.json` files into the server's `vexbot_kits` folder (next to the world folders; it is created the first time a kit is saved).
3. `/vexbot givekit Inferno <player>`, or pick them in VexBot's kit menu for bots.

The elemental weapons are stored as the vanilla items they are (a netherite sword, a mace, a trident, a bow, netherite armor) with the Elementals tag, so VexBot bots use them like any sword, mace, trident or bow.

`tools/gen_kits.py` generates the kits; `elemental_gear.json` is the elemental gear as VexBot saves it (`/vexbot createkit`).
