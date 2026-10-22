# Elementals arenas

Five PvP arenas, one per element, as Litematica schematics. They use vanilla blocks only (no mod needed to build them) and are saved for Minecraft 1.21.1, so Litematica loads them on 1.21.1 and newer, including 1.21.11.

Each arena is 79 × 40 × 79:
- a round fighting floor 65 blocks across,
- a 3 thick wall, 12 blocks high, with two rows of windows, a walkway and battlements on top,
- eight towers on the wall, and two gates (east and west, 5 wide and 5 tall),
- a big structure of its element in the middle (climbable, for height and Wind Mace attacks), cover around it,
- a spawn pad at the north and south ends.

| File | Element structure | Theme |
|---|---|---|
| `fire_arena.litematic` | A volcano with a lava crater and smoke | Blackstone and nether brick, a lava moat outside the walls with bridges at the gates, basalt columns |
| `wind_arena.litematic` | A tornado of cloud and glass | Quartz and calcite swirl floor, glass walls, six cloud platforms around the tornado |
| `water_arena.litematic` | A three-tier fountain | Prismarine, sea lanterns, water channels to the walls, coral reefs |
| `lightning_arena.litematic` | A copper tesla tower struck by a giant lightning bolt | Deepslate with waxed copper rings, copper bulbs, conductors with lightning rods |
| `earth_arena.litematic` | A giant tree with roots and an azalea canopy | Moss, mud and mossy stone, boulders for cover, froglights |

To use one: put the file in your `.minecraft/schematics` folder, open Litematica's menu (M by default), choose **Load Schematics**, select the arena and place it. `*_3d.png` are 3D previews and the other `.png` files top-down views.

`tools/gen_arenas.py` generates the schematics and the top-down previews.
