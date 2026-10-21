import { system, world } from "@minecraft/server";
import { buildIsland, fill, hash01, setBlock } from "./build.js";
import { NS } from "./constants.js";
import { tell } from "./state.js";

/**
 * The Aether: Bedrock add-ons cannot add dimensions, so it is a layer of floating islands high above the
 * Overworld. Players who came through an Aether portal carry AETHER_TAG; islands are generated around them.
 */
export const AETHER_TAG = "elementals_aether";
export const AETHER_Y = 230;
const ISLAND_CELL = 40;
const GENERATE_RANGE = 72;
const LEAVE_BELOW_Y = 170;

const ISLAND_BLOCKS = { top: `${NS}:aether_grass`, mid: `${NS}:aether_dirt`, base: `${NS}:holystone` };

function islandAt(ix, iz) {
  if (hash01(ix, iz, 101) > 0.55) return undefined;
  return {
    x: ix * ISLAND_CELL + 8 + Math.floor(hash01(ix, iz, 102) * (ISLAND_CELL - 16)),
    z: iz * ISLAND_CELL + 8 + Math.floor(hash01(ix, iz, 103) * (ISLAND_CELL - 16)),
    y: 205 + Math.floor(hash01(ix, iz, 104) * 45),
    radius: 6 + Math.floor(hash01(ix, iz, 105) * 9),
  };
}

function tree(dimension, x, y, z, height) {
  fill(dimension, x - 2, y + height - 2, z - 2, x + 2, y + height, z + 2, `${NS}:skyroot_leaves`, ["minecraft:air"]);
  fill(dimension, x - 1, y + height + 1, z - 1, x + 1, y + height + 1, z + 1, `${NS}:skyroot_leaves`, ["minecraft:air"]);
  fill(dimension, x, y, z, x, y + height - 1, z, `${NS}:skyroot_log`);
}

function decorate(dimension, island, ix, iz) {
  const { x, y, z, radius } = island;
  const trees = radius > 8 ? 2 : 1;
  for (let i = 0; i < trees; i++) {
    const tx = x + Math.floor((hash01(ix, iz, 110 + i) - 0.5) * radius);
    const tz = z + Math.floor((hash01(iz, ix, 120 + i) - 0.5) * radius);
    tree(dimension, tx, y + 1, tz, 4 + Math.floor(hash01(ix, iz, 130 + i) * 3));
  }
  for (let i = 0; i < radius; i++) {
    const fx = x + Math.floor((hash01(ix, iz, 140 + i) - 0.5) * radius * 1.4);
    const fz = z + Math.floor((hash01(iz, ix, 150 + i) - 0.5) * radius * 1.4);
    fill(dimension, fx, y + 1, fz, fx, y + 1, fz, `${NS}:skybloom`, ["minecraft:air"]);
  }
  // Sky crystal and, sometimes, Elemental Ore inside the stone.
  setBlock(dimension, x, y - 4, z, `${NS}:sky_crystal`);
  if (hash01(ix, iz, 160) < 0.35) setBlock(dimension, x + 1, y - 5, z, `${NS}:elemental_ore`);
}

function spawnLife(dimension, island, ix, iz) {
  const at = { x: island.x + 0.5, y: island.y + 1, z: island.z + 0.5 };
  const roll = hash01(ix, iz, 170);
  try {
    if (roll < 0.3) {
      dimension.spawnEntity(`${NS}:cloud_sheep`, at);
      dimension.spawnEntity(`${NS}:cloud_sheep`, { x: at.x + 1, y: at.y, z: at.z });
    } else if (roll < 0.45) {
      dimension.spawnEntity(`${NS}:sky_glider`, at);
    } else if (roll < 0.55) {
      dimension.spawnEntity(`${NS}:storm_wisp`, { x: at.x, y: at.y + 2, z: at.z });
    }
  } catch {
    // Peaceful difficulty refuses hostile mobs.
  }
}

function generateAround(player) {
  const dimension = player.dimension;
  const p = player.location;
  const r = Math.ceil(GENERATE_RANGE / ISLAND_CELL);
  const icx = Math.floor(p.x / ISLAND_CELL);
  const icz = Math.floor(p.z / ISLAND_CELL);
  for (let ix = icx - r; ix <= icx + r; ix++) {
    for (let iz = icz - r; iz <= icz + r; iz++) {
      const k = `${NS}:island:${ix}:${iz}`;
      if (world.getDynamicProperty(k)) continue;
      const island = islandAt(ix, iz);
      if (!island) {
        world.setDynamicProperty(k, true);
        continue;
      }
      if (Math.hypot(island.x - p.x, island.z - p.z) > GENERATE_RANGE) continue;
      if (!dimension.isChunkLoaded({ x: island.x, y: island.y, z: island.z })) continue;
      world.setDynamicProperty(k, true);
      buildIsland(dimension, island.x, island.y, island.z, island.radius, Math.max(4, Math.floor(island.radius * 0.8)), ISLAND_BLOCKS);
      decorate(dimension, island, ix, iz);
      spawnLife(dimension, island, ix, iz);
      return; // one island per player per pass keeps ticks short
    }
  }
}

/** A guaranteed island to land on, under an arriving player. */
export function buildArrivalIsland(dimension, x, z) {
  buildIsland(dimension, x, AETHER_Y - 1, z, 9, 7, ISLAND_BLOCKS);
  return { x, y: AETHER_Y, z };
}

export function registerAether() {
  system.runInterval(() => {
    for (const player of world.getAllPlayers()) {
      if (!player.hasTag(AETHER_TAG) || player.dimension.id !== "minecraft:overworld") continue;
      if (player.location.y < LEAVE_BELOW_Y) {
        player.removeTag(AETHER_TAG);
        player.addEffect("slow_falling", 30 * 20, { amplifier: 0, showParticles: false });
        tell(player, "§bYou fell out of the Aether.");
        continue;
      }
      generateAround(player);
    }
  }, 10);
}
