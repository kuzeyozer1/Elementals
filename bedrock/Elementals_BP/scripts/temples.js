import { system, world } from "@minecraft/server";
import { buildIsland, fill, hash01, setBlock } from "./build.js";
import { ITEMS, NS } from "./constants.js";
import { AETHER_TAG } from "./aether.js";
import { tell } from "./state.js";

/**
 * Temples sit one per 640x640 cell of a hidden grid, at a seeded spot inside the cell.
 * A temple is built when a player first comes near it, and its boss spawns once from the temple core.
 *   Overworld: Earth Temple on land, Water Temple on the sea floor, Lightning Temple in Storm Plains.
 *   Nether: Fire Temple.  Aether (sky islands): Wind Temple on its own island.
 */
const CELL = 640;
const SIZE = 25;
const HALF = 12;
const BUILD_RANGE = 80;
const STORM_BIOME = `${NS}:storm_plains`;

const MATERIALS = {
  fire: { wall: "minecraft:nether_brick", accent: "minecraft:red_nether_brick", floor: "minecraft:polished_blackstone_bricks", pillar: "minecraft:chiseled_nether_bricks", light: "minecraft:shroomlight", window: "minecraft:red_stained_glass", fill: "minecraft:air", foundation: "minecraft:blackstone" },
  wind: { wall: `${NS}:holystone_bricks`, accent: `${NS}:sky_crystal`, floor: `${NS}:polished_holystone`, pillar: `${NS}:skyroot_log`, light: `${NS}:sky_crystal`, window: `${NS}:sky_glass`, fill: "minecraft:air", foundation: `${NS}:holystone` },
  water: { wall: "minecraft:prismarine_bricks", accent: "minecraft:dark_prismarine", floor: "minecraft:prismarine", pillar: "minecraft:dark_prismarine", light: "minecraft:sea_lantern", window: "minecraft:blue_stained_glass", fill: "minecraft:water", foundation: "minecraft:prismarine" },
  lightning: { wall: `${NS}:storm_stone_bricks`, accent: `${NS}:charged_stone`, floor: `${NS}:polished_storm_stone`, pillar: `${NS}:charged_stone`, light: `${NS}:charged_stone`, window: `${NS}:fulgurite_glass`, fill: "minecraft:air", foundation: `${NS}:storm_stone` },
  earth: { wall: "minecraft:mossy_stone_bricks", accent: "minecraft:stone_bricks", floor: "minecraft:mossy_cobblestone", pillar: "minecraft:polished_andesite", light: "minecraft:verdant_froglight", window: "minecraft:green_stained_glass", fill: "minecraft:air", foundation: "minecraft:cobblestone" },
};

const OPEN = ["minecraft:air", "minecraft:water", "minecraft:flowing_water", "minecraft:lava", "minecraft:flowing_lava", "minecraft:seagrass", "minecraft:kelp", "minecraft:short_grass", "minecraft:tall_grass"];

export function realmOf(player) {
  const dim = player.dimension.id;
  if (dim === "minecraft:nether") return "nether";
  if (dim === "minecraft:overworld") return player.hasTag(AETHER_TAG) ? "aether" : "overworld";
  return undefined;
}

function cellCenter(realm, cx, cz) {
  const salt = realm === "nether" ? 11 : realm === "aether" ? 23 : 37;
  const margin = 96;
  return {
    x: cx * CELL + margin + Math.floor(hash01(cx, cz, salt) * (CELL - 2 * margin)),
    z: cz * CELL + margin + Math.floor(hash01(cz, cx, salt + 1) * (CELL - 2 * margin)),
  };
}

function key(realm, cx, cz) {
  return `${NS}:temple:${realm}:${cx}:${cz}`;
}

export function templeState(realm, cx, cz) {
  return world.getDynamicProperty(key(realm, cx, cz));
}

export function markCleared(templeKey) {
  if (templeKey) world.setDynamicProperty(templeKey, "cleared");
}

// ---------------------------------------------------------------- building

function build(dimension, element, ox, floorY, oz, templeKey) {
  const m = MATERIALS[element];
  const last = SIZE - 1;
  const box = (x1, y1, z1, x2, y2, z2, block) => fill(dimension, ox + x1, floorY + y1, oz + z1, ox + x2, floorY + y2, oz + z2, block);

  if (element === "wind") {
    buildIsland(dimension, ox + HALF, floorY, oz + HALF, 17, 9, { top: `${NS}:aether_grass`, mid: `${NS}:aether_dirt`, base: `${NS}:holystone` });
  } else {
    // Solid footing under the hall, replacing only air and liquids.
    fill(dimension, ox, floorY - 8, oz, ox + last, floorY - 1, oz + last, m.foundation, OPEN);
  }

  // Shell, hollow inside, floor and roof.
  box(0, 0, 0, last, 11, last, m.wall);
  box(1, 1, 1, last - 1, 10, last - 1, m.fill);
  box(0, 0, 0, last, 0, last, m.floor);
  box(0, 11, 0, last, 11, last, m.wall);
  // Clear trees and terrain above the roof on land.
  if (element === "earth" || element === "lightning") box(0, 12, 0, last, 24, last, "minecraft:air");
  // Accent bands and corner pillars.
  for (const y of [1, 10]) {
    box(1, y, 0, last - 1, y, 0, m.accent);
    box(1, y, last, last - 1, y, last, m.accent);
    box(0, y, 1, 0, y, last - 1, m.accent);
    box(last, y, 1, last, y, last - 1, m.accent);
  }
  for (const [x, z] of [[0, 0], [last, 0], [0, last], [last, last]]) box(x, 0, z, x, 11, z, m.pillar);
  // Windows.
  for (const [a, b] of [[5, 7], [17, 19]]) {
    box(a, 5, 0, b, 7, 0, m.window);
    box(a, 5, last, b, 7, last, m.window);
    box(0, 5, a, 0, 7, b, m.window);
    box(last, 5, a, last, 7, b, m.window);
  }
  // Inner pillars with lights, floor lights.
  for (const [x, z] of [[5, 5], [5, 19], [19, 5], [19, 19]]) {
    box(x, 1, z, x, 10, z, m.pillar);
    box(x, 6, z, x, 6, z, m.light);
  }
  for (const [x, z] of [[12, 4], [12, 20], [4, 12], [20, 12]]) box(x, 0, z, x, 0, z, m.light);
  // Entrance on the south side.
  box(11, 1, last, 13, 4, last, m.fill);
  // Element details.
  if (element === "fire") for (const [x, z] of [[2, 2], [22, 2], [2, 22], [22, 22]]) box(x, 0, z, x, 0, z, "minecraft:lava");
  if (element === "lightning") for (const [x, z] of [[0, 0], [last, 0], [0, last], [last, last], [12, 12]]) box(x, 12, z, x, 12, z, m.accent);
  if (element === "earth") {
    for (let i = 0; i < 40; i++) {
      const x = 1 + Math.floor(hash01(ox + i, oz, 5) * (last - 1));
      const z = 1 + Math.floor(hash01(oz + i, ox, 6) * (last - 1));
      if (Math.abs(x - 12) > 1 || Math.abs(z - 12) > 1) box(x, 0, z, x, 0, z, "minecraft:moss_block");
    }
  }
  // Boss altar and core. The core summons the boss once, when a player comes close.
  box(11, 0, 11, 13, 0, 13, m.accent);
  setBlock(dimension, ox + 12, floorY + 1, oz + 12, `${NS}:${element}_temple_core`);
  world.setDynamicProperty(`${NS}:core:${dimension.id}:${ox + 12}:${floorY + 1}:${oz + 12}`, templeKey);
}

function surfaceY(dimension, x, z, throughWater) {
  const top = dimension.getTopmostBlock({ x, z });
  if (!top) return undefined;
  let y = top.location.y;
  if (throughWater) {
    let block = top;
    while (block && y > -60 && OPEN.includes(block.typeId)) {
      y--;
      block = dimension.getBlock({ x, y, z });
    }
  }
  return y;
}

function tryBuild(player, realm, cx, cz) {
  const k = key(realm, cx, cz);
  if (world.getDynamicProperty(k)) return;
  const center = cellCenter(realm, cx, cz);
  const dimension = player.dimension;
  const p = player.location;
  if (Math.hypot(center.x - p.x, center.z - p.z) > BUILD_RANGE) return;
  const probeY = realm === "aether" ? 240 : 64;
  for (const [dx, dz] of [[-16, -16], [16, -16], [-16, 16], [16, 16], [0, 0]]) {
    if (!dimension.isChunkLoaded({ x: center.x + dx, y: probeY, z: center.z + dz })) return;
  }

  let element;
  let floorY;
  if (realm === "nether") {
    element = "fire";
    floorY = 40;
  } else if (realm === "aether") {
    element = "wind";
    floorY = 240;
  } else {
    const top = surfaceY(dimension, center.x, center.z, false);
    if (top === undefined) return;
    const biome = dimension.getBiome({ x: center.x, y: top, z: center.z }).id;
    if (biome.includes("ocean")) {
      element = "water";
      floorY = surfaceY(dimension, center.x, center.z, true);
    } else if (biome === STORM_BIOME) {
      element = "lightning";
      floorY = top;
    } else {
      element = "earth";
      floorY = top;
    }
  }
  if (floorY === undefined) return;
  world.setDynamicProperty(k, `built:${element}`);
  build(dimension, element, center.x - HALF, floorY, center.z - HALF, k);
}

// ---------------------------------------------------------------- Temple Compass

const ARROWS = ["↑", "↗", "→", "↘", "↓", "↙", "←", "↖"];

/** The nearest temple in this realm whose boss has not been defeated. */
export function nearestTemple(player) {
  const realm = realmOf(player);
  if (!realm) return undefined;
  const p = player.location;
  const pcx = Math.floor(p.x / CELL);
  const pcz = Math.floor(p.z / CELL);
  let best;
  for (let cx = pcx - 3; cx <= pcx + 3; cx++) {
    for (let cz = pcz - 3; cz <= pcz + 3; cz++) {
      if (templeState(realm, cx, cz) === "cleared") continue;
      const c = cellCenter(realm, cx, cz);
      const distance = Math.hypot(c.x - p.x, c.z - p.z);
      if (!best || distance < best.distance) best = { ...c, distance };
    }
  }
  return best;
}

function showCompass(player) {
  const target = nearestTemple(player);
  if (!target) {
    tell(player, "§7Temple Compass: no temples here", 12);
    return;
  }
  const dx = target.x - player.location.x;
  const dz = target.z - player.location.z;
  // Minecraft yaw: 0 = south (+z), 90 = west (-x).
  const targetYaw = (Math.atan2(-dx, dz) * 180) / Math.PI;
  let relative = targetYaw - player.getRotation().y;
  relative = ((relative % 360) + 540) % 360 - 180;
  const arrow = ARROWS[Math.round(((relative + 360) % 360) / 45) % 8];
  tell(player, `§6Temple ${arrow} §f${Math.round(target.distance)} blocks`, 12);
}

// ---------------------------------------------------------------- registration

export function registerTemples() {
  system.runInterval(() => {
    for (const player of world.getAllPlayers()) {
      const realm = realmOf(player);
      if (!realm) continue;
      const p = player.location;
      const pcx = Math.floor(p.x / CELL);
      const pcz = Math.floor(p.z / CELL);
      for (let cx = pcx - 1; cx <= pcx + 1; cx++) {
        for (let cz = pcz - 1; cz <= pcz + 1; cz++) tryBuild(player, realm, cx, cz);
      }
    }
  }, 40);

  system.runInterval(() => {
    for (const player of world.getAllPlayers()) {
      const inventory = player.getComponent("minecraft:inventory")?.container;
      if (inventory?.getItem(player.selectedSlotIndex)?.typeId === ITEMS.templeCompass) showCompass(player);
    }
  }, 10);
}
