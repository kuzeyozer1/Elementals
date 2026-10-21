import { BlockVolume, world } from "@minecraft/server";

/** Deterministic 0..1 value for integer coordinates, mixed with the world seed. */
export function hash01(a, b, salt) {
  let h = seedHash() ^ Math.imul(a | 0, 0x27d4eb2d) ^ Math.imul(b | 0, 0x165667b1) ^ Math.imul(salt | 0, 0x9e3779b1);
  h = Math.imul(h ^ (h >>> 15), 0x85ebca6b);
  h = Math.imul(h ^ (h >>> 13), 0xc2b2ae35);
  h ^= h >>> 16;
  return (h >>> 0) / 4294967296;
}

let cachedSeed;
function seedHash() {
  if (cachedSeed === undefined) {
    let h = 7;
    for (const ch of String(world.seed ?? "0")) h = Math.imul(h, 31) + ch.charCodeAt(0);
    cachedSeed = h | 0;
  }
  return cachedSeed;
}

/** Fills a box (inclusive corners). `onlyReplace` limits it to replacing those block types. */
export function fill(dimension, x1, y1, z1, x2, y2, z2, block, onlyReplace) {
  const options = { ignoreChunkBoundErrors: true };
  if (onlyReplace) options.blockFilter = { includeTypes: onlyReplace };
  try {
    dimension.fillBlocks(new BlockVolume({ x: x1, y: y1, z: z1 }, { x: x2, y: y2, z: z2 }), block, options);
  } catch {
    // Outside the world height, or a chunk unloaded meanwhile.
  }
}

export function setBlock(dimension, x, y, z, block) {
  fill(dimension, x, y, z, x, y, z, block);
}

/** Whether every chunk touched by the square around (x, z) is loaded. */
export function areaLoaded(dimension, x, y, z, radius) {
  for (const dx of [-radius, 0, radius]) {
    for (const dz of [-radius, 0, radius]) {
      if (!dimension.isChunkLoaded({ x: x + dx, y, z: z + dz })) return false;
    }
  }
  return true;
}

/** A floating island: grass on top, dirt, then stone tapering downwards. */
export function buildIsland(dimension, cx, topY, cz, radius, depth, blocks) {
  for (let d = 0; d <= depth; d++) {
    const r = radius * Math.pow(1 - d / (depth + 1), 0.7);
    const block = d === 0 ? blocks.top : d <= 2 ? blocks.mid : blocks.base;
    for (let dz = -Math.floor(r); dz <= Math.floor(r); dz++) {
      const half = Math.floor(Math.sqrt(Math.max(0, r * r - dz * dz)));
      fill(dimension, cx - half, topY - d, cz + dz, cx + half, topY - d, cz + dz, block);
    }
  }
}
