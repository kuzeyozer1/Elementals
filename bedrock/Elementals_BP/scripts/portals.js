import { BlockPermutation, EquipmentSlot, GameMode, ItemStack, system, world } from "@minecraft/server";
import { buildArrivalIsland, AETHER_TAG } from "./aether.js";
import { fill } from "./build.js";
import { ITEMS, NS } from "./constants.js";
import { tell } from "./state.js";

/**
 * Portals, like Nether portals: a rectangular frame, inside 2-21 wide and 3-21 tall.
 *   Aether portal: a glowstone frame, lit by using a water bucket on it.
 *   Lightning portal: an obsidian frame (lit or not) lit with Flint and Copper, or struck by lightning on its top obsidian.
 * Standing inside one for 4 seconds (at once in Creative) takes you there. The way back is a portal at the arrival point.
 */
export const AETHER_PORTAL = `${NS}:aether_portal`;
export const LIGHTNING_PORTAL = `${NS}:lightning_portal`;
const AXIS_STATE = `${NS}:axis`;
const STORM_BIOME = `${NS}:storm_plains`;
const MAX_SIZE = 21;
const TRAVEL_TICKS = 80;
const RETURN_KEY = `${NS}:return`;

const INSIDE = ["minecraft:air", "minecraft:fire", "minecraft:portal", AETHER_PORTAL, LIGHTNING_PORTAL];

// ---------------------------------------------------------------- frame detection

function typeAt(dimension, x, y, z) {
  try {
    return dimension.getBlock({ x, y, z })?.typeId;
  } catch {
    return undefined;
  }
}

/**
 * Finds a complete frame of `frameType` around (x, y, z) in the plane of `axis`.
 * Returns { axis, x, y, z (lower corner), width, height, dx, dz (direction along the width) }.
 */
function findOnAxis(dimension, x, y, z, axis, frameType) {
  const isFrame = (t) => t === frameType;
  const isInside = (t) => INSIDE.includes(t);
  // Width runs towards -x for the X axis and +z for the Z axis, like the vanilla shape.
  const dx = axis === "x" ? -1 : 0;
  const dz = axis === "x" ? 0 : 1;
  if (!isInside(typeAt(dimension, x, y, z))) return undefined;

  let by = y;
  while (by > y - MAX_SIZE && isInside(typeAt(dimension, x, by - 1, z))) by--;

  const widthFrom = (sx, sz, ddx, ddz) => {
    for (let i = 0; i <= MAX_SIZE; i++) {
      const t = typeAt(dimension, sx + ddx * i, by, sz + ddz * i);
      if (!isInside(t)) return isFrame(t) ? i : 0;
      if (!isFrame(typeAt(dimension, sx + ddx * i, by - 1, sz + ddz * i))) return 0;
    }
    return 0;
  };
  // Walk to the far end in the opposite direction, then measure the width from there.
  const back = widthFrom(x, z, -dx, -dz) - 1;
  if (back < 0) return undefined;
  const cx = x - dx * back;
  const cz = z - dz * back;
  const width = widthFrom(cx, cz, dx, dz);
  if (width < 2 || width > MAX_SIZE) return undefined;

  let height = 0;
  rows: for (; height < MAX_SIZE; height++) {
    const yy = by + height;
    if (!isFrame(typeAt(dimension, cx - dx, yy, cz - dz))) break;
    if (!isFrame(typeAt(dimension, cx + dx * width, yy, cz + dz * width))) break;
    for (let j = 0; j < width; j++) {
      if (!isInside(typeAt(dimension, cx + dx * j, yy, cz + dz * j))) break rows;
    }
  }
  if (height < 3) return undefined;
  for (let j = 0; j < width; j++) {
    if (!isFrame(typeAt(dimension, cx + dx * j, by + height, cz + dz * j))) return undefined;
  }
  return { axis, x: cx, y: by, z: cz, width, height, dx, dz };
}

function findFrame(dimension, x, y, z, frameType) {
  return findOnAxis(dimension, x, y, z, "x", frameType) ?? findOnAxis(dimension, x, y, z, "z", frameType);
}

function fillFrame(dimension, frame, portalId) {
  const permutation = BlockPermutation.resolve(portalId, { [AXIS_STATE]: frame.axis });
  const x2 = frame.x + frame.dx * (frame.width - 1);
  const z2 = frame.z + frame.dz * (frame.width - 1);
  fill(dimension, Math.min(frame.x, x2), frame.y, Math.min(frame.z, z2), Math.max(frame.x, x2), frame.y + frame.height - 1, Math.max(frame.z, z2), permutation);
}

/** Positions to search from when a frame block is clicked: the face it points to, and above and below. */
function candidates(block, face) {
  const offsets = { Up: [0, 1, 0], Down: [0, -1, 0], North: [0, 0, -1], South: [0, 0, 1], West: [-1, 0, 0], East: [1, 0, 0] };
  const [ox, oy, oz] = offsets[face] ?? [0, 1, 0];
  const { x, y, z } = block.location;
  return [[x + ox, y + oy, z + oz], [x, y + 1, z], [x, y - 1, z]];
}

function lightFrom(dimension, block, face, frameType, portalId) {
  for (const [x, y, z] of candidates(block, face)) {
    const frame = findFrame(dimension, x, y, z, frameType);
    if (frame) {
      fillFrame(dimension, frame, portalId);
      return frame;
    }
  }
  return undefined;
}

// ---------------------------------------------------------------- lighting

function onInteract(event) {
  const { player, block, blockFace, itemStack } = event;
  if (!itemStack) return;
  const dimension = block.dimension;

  if (itemStack.typeId === "minecraft:water_bucket" && block.typeId === "minecraft:glowstone") {
    const found = candidates(block, blockFace).some(([x, y, z]) => findFrame(dimension, x, y, z, "minecraft:glowstone"));
    if (!found) return;
    event.cancel = true;
    system.run(() => {
      if (!lightFrom(dimension, block, blockFace, "minecraft:glowstone", AETHER_PORTAL)) return;
      dimension.playSound("bucket.empty_water", block.location);
      dimension.playSound("block.end_portal.spawn", block.location, { volume: 0.5, pitch: 1.4 });
      if (player.getGameMode() !== GameMode.Creative) {
        player.getComponent("minecraft:equippable")?.setEquipment(EquipmentSlot.Mainhand, new ItemStack("minecraft:bucket", 1));
      }
    });
    return;
  }

  if (itemStack.typeId === ITEMS.flintAndCopper) {
    // Flint and Copper only lights portals; on anything else it does nothing.
    if (block.typeId !== "minecraft:obsidian" && block.typeId !== "minecraft:portal") return;
    event.cancel = true;
    system.run(() => {
      const frame =
        block.typeId === "minecraft:portal"
          ? findFrame(dimension, block.location.x, block.location.y, block.location.z, "minecraft:obsidian")
          : undefined;
      if (frame) fillFrame(dimension, frame, LIGHTNING_PORTAL);
      else if (!lightFrom(dimension, block, blockFace, "minecraft:obsidian", LIGHTNING_PORTAL)) return;
      dimension.playSound("fire.ignite", block.location, { pitch: 1.2 });
      dimension.playSound("ambient.weather.lightning.impact", block.location, { volume: 0.6, pitch: 1.5 });
      if (player.getGameMode() !== GameMode.Creative) wearItem(player);
    });
  }
}

function wearItem(player) {
  const equippable = player.getComponent("minecraft:equippable");
  const stack = equippable?.getEquipment(EquipmentSlot.Mainhand);
  const durability = stack?.getComponent("minecraft:durability");
  if (!durability) return;
  if (durability.damage + 1 >= durability.maxDurability) {
    equippable.setEquipment(EquipmentSlot.Mainhand, undefined);
    player.playSound("random.break");
  } else {
    durability.damage += 1;
    equippable.setEquipment(EquipmentSlot.Mainhand, stack);
  }
}

/** Lightning striking the top obsidian of a Nether portal frame turns it into a Lightning portal. */
function onLightning(dimension, location) {
  const x = Math.floor(location.x);
  const z = Math.floor(location.z);
  let y = Math.floor(location.y);
  // The bolt sits on top of the block it struck.
  for (let i = 0; i < 3 && typeAt(dimension, x, y, z) !== "minecraft:obsidian"; i++) y--;
  if (typeAt(dimension, x, y, z) !== "minecraft:obsidian") return;
  const frame = findFrame(dimension, x, y - 1, z, "minecraft:obsidian");
  if (frame && frame.y + frame.height === y) fillFrame(dimension, frame, LIGHTNING_PORTAL);
}

// ---------------------------------------------------------------- travel

const travelers = new Map(); // player id -> { ticks, mustLeave, arriving }

function portalAt(player) {
  const { x, y, z } = player.location;
  for (const yy of [y, y + 1]) {
    const t = typeAt(player.dimension, Math.floor(x), Math.floor(yy), Math.floor(z));
    if (t === AETHER_PORTAL || t === LIGHTNING_PORTAL) return t;
  }
  return undefined;
}

/** A small portal next to the arrival point, made of the right frame, so players can go back. */
function buildReturnPortal(dimension, x, y, z, frameBlock, portalId, platform) {
  // Frame 4 wide x 5 tall (inside 2x3) along x, two blocks north of the arrival point.
  const pz = z - 3;
  fill(dimension, x - 3, y - 1, pz - 2, x + 3, y - 1, pz + 2, platform);
  fill(dimension, x - 3, y, pz - 2, x + 3, y + 4, pz + 2, "minecraft:air");
  fill(dimension, x - 1, y - 1, pz, x + 2, y + 3, pz, frameBlock);
  fill(dimension, x, y, pz, x + 1, y + 2, pz, BlockPermutation.resolve(portalId, { [AXIS_STATE]: "x" }));
}

function overworld() {
  return world.getDimension("minecraft:overworld");
}

function rememberReturn(player) {
  const { x, y, z } = player.location;
  player.setDynamicProperty(RETURN_KEY, JSON.stringify({ dim: player.dimension.id, x, y, z }));
}

function goBack(player) {
  let target;
  try {
    target = JSON.parse(player.getDynamicProperty(RETURN_KEY) ?? "null");
  } catch {
    target = null;
  }
  player.removeTag(AETHER_TAG);
  player.setDynamicProperty(RETURN_KEY, undefined);
  if (target) {
    player.teleport({ x: target.x, y: target.y, z: target.z }, { dimension: world.getDimension(target.dim) });
  } else {
    const spawn = world.getDefaultSpawnLocation();
    player.teleport({ x: spawn.x + 0.5, y: Math.min(spawn.y, 200), z: spawn.z + 0.5 }, { dimension: overworld() });
    player.addEffect("slow_falling", 20 * 20, { showParticles: false });
  }
}

function travel(player, portal) {
  const state = travelers.get(player.id);
  state.mustLeave = true;
  state.ticks = 0;
  if (portal === AETHER_PORTAL) {
    if (player.hasTag(AETHER_TAG)) {
      goBack(player);
      tell(player, "§fYou return from the Aether.");
      return;
    }
    rememberReturn(player);
    const x = Math.floor(player.location.x);
    const z = Math.floor(player.location.z);
    player.addTag(AETHER_TAG);
    player.teleport({ x: x + 0.5, y: 236, z: z + 0.5 }, { dimension: overworld() });
    player.addEffect("slow_falling", 10 * 20, { showParticles: false });
    state.arriving = { kind: "aether", x, z, since: system.currentTick };
    tell(player, "§fWelcome to the Aether.");
    return;
  }

  // Lightning portal.
  const inStorm = player.dimension.id === "minecraft:overworld" && player.dimension.getBiome(player.location)?.id === STORM_BIOME;
  if (inStorm && player.getDynamicProperty(RETURN_KEY)) {
    goBack(player);
    tell(player, "§eYou leave the Lightning Dimension.");
    return;
  }
  const from = player.dimension.id === "minecraft:overworld" ? player.location : { x: player.location.x * 8, y: 64, z: player.location.z * 8 };
  let spot;
  try {
    spot = overworld().calculateClosestBiomeFromSeed({ x: from.x + 400, y: 64, z: from.z }, STORM_BIOME);
  } catch {
    spot = undefined;
  }
  if (!spot) {
    tell(player, "§cThe storm could not be reached.");
    return;
  }
  rememberReturn(player);
  player.removeTag(AETHER_TAG);
  const x = Math.floor(spot.x);
  const z = Math.floor(spot.z);
  player.teleport({ x: x + 0.5, y: 200, z: z + 0.5 }, { dimension: overworld() });
  player.addEffect("slow_falling", 20 * 20, { showParticles: false });
  player.addEffect("resistance", 10 * 20, { amplifier: 4, showParticles: false });
  state.arriving = { kind: "storm", x, z, since: system.currentTick };
  tell(player, "§eYou enter the Lightning Dimension.");
}

/** After a teleport the destination chunks load over a few ticks; land the player and build the way back then. */
function finishArrival(player, state) {
  const a = state.arriving;
  const dimension = player.dimension;
  if (!dimension.isChunkLoaded({ x: a.x, y: 64, z: a.z })) {
    if (system.currentTick - a.since > 20 * 30) state.arriving = undefined;
    return;
  }
  state.arriving = undefined;
  if (a.kind === "aether") {
    const spot = buildArrivalIsland(dimension, a.x, a.z);
    buildReturnPortal(dimension, a.x, spot.y, a.z, "minecraft:glowstone", AETHER_PORTAL, `${NS}:holystone`);
    player.teleport({ x: a.x + 0.5, y: spot.y, z: a.z + 0.5 });
  } else {
    const top = dimension.getTopmostBlock({ x: a.x, z: a.z });
    const y = (top?.location.y ?? 64) + 1;
    buildReturnPortal(dimension, a.x, y, a.z, "minecraft:obsidian", LIGHTNING_PORTAL, `${NS}:storm_stone`);
    player.teleport({ x: a.x + 0.5, y, z: a.z + 0.5 });
  }
  player.removeEffect("slow_falling");
}

function tick() {
  for (const player of world.getAllPlayers()) {
    let state = travelers.get(player.id);
    if (!state) travelers.set(player.id, (state = { ticks: 0, mustLeave: false, arriving: undefined }));
    if (state.arriving) {
      finishArrival(player, state);
      continue;
    }
    const portal = portalAt(player);
    if (!portal) {
      state.mustLeave = false;
      state.ticks = 0;
      continue;
    }
    if (state.mustLeave) continue;
    state.ticks += 5;
    if (portal === LIGHTNING_PORTAL && state.ticks % 20 === 5) {
      player.dimension.spawnParticle("minecraft:electric_spark_particle", { ...player.location, y: player.location.y + 1 });
    }
    const needed = player.getGameMode() === GameMode.Creative ? 5 : TRAVEL_TICKS;
    if (state.ticks >= needed) travel(player, portal);
  }
}

export function registerPortals() {
  world.beforeEvents.playerInteractWithBlock.subscribe(onInteract);
  world.afterEvents.entitySpawn.subscribe(({ entity }) => {
    if (entity.typeId !== "minecraft:lightning_bolt") return;
    const dimension = entity.dimension;
    const location = entity.location;
    system.run(() => onLightning(dimension, location));
  });
  world.afterEvents.playerLeave.subscribe(({ playerId }) => travelers.delete(playerId));
  system.runInterval(tick, 5);
}
