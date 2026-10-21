import { EntityDamageCause, GameMode, WeatherType, system, world } from "@minecraft/server";
import { NS } from "./constants.js";

/**
 * The Lightning Dimension: Bedrock add-ons cannot add dimensions, so it is the Storm Plains biome of the Overworld.
 * There is always a thunderstorm while a player is inside it (the lightning is only for looks).
 * Also the attacks of its mobs: Storm Wisps zap players from a distance and Sparks shock what they bite.
 */
const STORM_BIOME = `${NS}:storm_plains`;
let stormForced = false;
let stormSetTick = 0;

function inStorm(player) {
  if (player.dimension.id !== "minecraft:overworld") return false;
  try {
    return player.dimension.getBiome(player.location)?.id === STORM_BIOME;
  } catch {
    return false;
  }
}

function stormTick() {
  const overworld = world.getDimension("minecraft:overworld");
  const stormPlayers = world.getAllPlayers().filter(inStorm);
  if (stormPlayers.length) {
    if (!stormForced || system.currentTick - stormSetTick > 20 * 45) {
      overworld.setWeather(WeatherType.Thunder, 20 * 60);
      stormSetTick = system.currentTick;
    }
    stormForced = true;
    for (const player of stormPlayers) {
      if (Math.random() < 0.15) {
        const angle = Math.random() * Math.PI * 2;
        const distance = 24 + Math.random() * 40;
        const x = player.location.x + Math.cos(angle) * distance;
        const z = player.location.z + Math.sin(angle) * distance;
        const top = overworld.getTopmostBlock({ x, z });
        if (top) {
          const at = { x, y: top.location.y + 1, z };
          player.spawnParticle(`${NS}:lightning`, at);
          player.playSound("ambient.weather.thunder", { location: at, volume: 0.8 });
        }
      }
    }
  } else if (stormForced) {
    stormForced = false;
    overworld.setWeather(WeatherType.Clear, 20 * 60 * 5);
  }
}

function zap(from, to, attacker) {
  const steps = 10;
  for (let i = 0; i <= steps; i++) {
    const f = i / steps;
    try {
      attacker.dimension.spawnParticle("minecraft:electric_spark_particle", {
        x: from.x + (to.x - from.x) * f,
        y: from.y + (to.y - from.y) * f,
        z: from.z + (to.z - from.z) * f,
      });
    } catch {
      return;
    }
  }
  attacker.dimension.playSound("ambient.weather.lightning.impact", to, { volume: 0.5, pitch: 2 });
}

const wispCooldowns = new Map();

function wispTick() {
  const overworld = world.getDimension("minecraft:overworld");
  for (const wisp of overworld.getEntities({ type: `${NS}:storm_wisp` })) {
    const left = (wispCooldowns.get(wisp.id) ?? 0) - 5;
    wispCooldowns.set(wisp.id, left);
    if (left > 0) continue;
    const target = overworld.getPlayers({ location: wisp.location, maxDistance: 16, excludeGameModes: [GameMode.Creative, GameMode.Spectator] })[0];
    if (!target) continue;
    wispCooldowns.set(wisp.id, 40);
    zap(wisp.getHeadLocation(), target.getHeadLocation(), wisp);
    try {
      target.applyDamage(3, { cause: EntityDamageCause.entityAttack, damagingEntity: wisp });
    } catch {
      // Died meanwhile.
    }
  }
}

export function registerStorm() {
  system.runInterval(stormTick, 40);
  system.runInterval(wispTick, 5);
  world.afterEvents.entityRemove.subscribe(({ removedEntityId }) => wispCooldowns.delete(removedEntityId));
  world.afterEvents.entityHitEntity.subscribe(({ damagingEntity, hitEntity }) => {
    if (damagingEntity?.typeId === `${NS}:spark` && hitEntity.isValid) {
      hitEntity.dimension.spawnParticle("minecraft:electric_spark_particle", { ...hitEntity.location, y: hitEntity.location.y + 1 });
      hitEntity.dimension.playSound("ambient.weather.lightning.impact", hitEntity.location, { volume: 0.3, pitch: 2 });
    }
  });
}
