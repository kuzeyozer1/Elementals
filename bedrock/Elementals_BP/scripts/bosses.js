import { EntityDamageCause, GameMode, ItemStack, system, world } from "@minecraft/server";
import { strike } from "./abilities.js";
import { ELEMENT_COLORS, NS, elementBlockId } from "./constants.js";
import { markCleared } from "./temples.js";

/**
 * The five temple bosses. Each temple core summons its boss once, when a player comes close.
 * Bosses have 500 health, a boss bar, stay at their temple, heal while nobody fights them,
 * and at half health become enraged: attacks come a third faster and helper mobs join.
 */
const BOSS_FAMILY = "elementals_boss";
const SPAWN_RANGE = 20;
const LEASH_RANGE = 22;
const COMBAT_RANGE = 32;
const TEMPLE_PROP = `${NS}:temple`;
const HOME_PROP = `${NS}:home`;
const PHASE_PROP = `${NS}:phase_two`;
const CORE_PREFIX = `${NS}:core:`;
const DIMENSIONS = ["minecraft:overworld", "minecraft:nether", "minecraft:the_end"];

const BOSS_NAMES = { fire: "Inferno Lord", wind: "Tempest", water: "Leviathan", lightning: "Storm Caller", earth: "Behemoth" };

function bossId(element) {
  return `${NS}:${element}_boss`;
}

function elementOf(entity) {
  const id = entity.typeId;
  return id.startsWith(`${NS}:`) && id.endsWith("_boss") ? id.slice(NS.length + 1, -5) : undefined;
}

// ---------------------------------------------------------------- per-boss runtime state

const states = new Map(); // entity id -> { ticks, scheduled: [{due, run}], charge }

function stateOf(boss) {
  let s = states.get(boss.id);
  if (!s) states.set(boss.id, (s = { ticks: 0, scheduled: [], chargeTicks: 0, chargeHit: false }));
  return s;
}

function phaseTwo(boss) {
  return boss.getDynamicProperty(PHASE_PROP) === true;
}

function every(boss, interval) {
  return phaseTwo(boss) ? Math.max(1, Math.floor((interval * 2) / 3)) : interval;
}

function due(boss, s, interval, offset) {
  const period = every(boss, interval);
  return s.ticks % period === offset % period;
}

function schedule(s, delay, run) {
  s.scheduled.push({ due: s.ticks + delay, run });
}

/** Survival and Adventure players near the boss. */
function playersNear(boss, range) {
  return boss.dimension.getPlayers({
    location: boss.location,
    maxDistance: range,
    excludeGameModes: [GameMode.Creative, GameMode.Spectator],
  });
}

function target(boss) {
  return playersNear(boss, COMBAT_RANGE)[0];
}

function hurt(player, boss, amount, cause = EntityDamageCause.entityAttack) {
  try {
    player.applyDamage(amount, { cause, damagingEntity: boss });
  } catch {
    // Died meanwhile.
  }
}

function horizontal(from, to, length) {
  const dx = to.x - from.x;
  const dz = to.z - from.z;
  const d = Math.hypot(dx, dz) || 1;
  return { x: (dx / d) * length, z: (dz / d) * length };
}

function push(player, x, y, z) {
  try {
    player.applyKnockback({ x, z }, y);
  } catch {
    // Not every entity can be knocked back.
  }
}

function particles(dimension, id, location, count, spread) {
  for (let i = 0; i < count; i++) {
    try {
      dimension.spawnParticle(id, {
        x: location.x + (Math.random() - 0.5) * 2 * spread.x,
        y: location.y + (Math.random() - 0.5) * 2 * spread.y,
        z: location.z + (Math.random() - 0.5) * 2 * spread.z,
      });
    } catch {
      return;
    }
  }
}

function summon(boss, type, count) {
  for (let i = 0; i < count; i++) {
    const angle = Math.random() * Math.PI * 2;
    const at = { x: boss.location.x + Math.cos(angle) * 3, y: boss.location.y + 0.5, z: boss.location.z + Math.sin(angle) * 3 };
    try {
      boss.dimension.spawnEntity(type, at);
      boss.dimension.spawnParticle("minecraft:huge_explosion_lab_misc_emitter", at);
    } catch {
      // Peaceful difficulty refuses hostile mobs.
    }
  }
}

function countNear(boss, type, range) {
  return boss.dimension.getEntities({ type, location: boss.location, maxDistance: range }).length;
}

// ---------------------------------------------------------------- attacks

function shootFireball(boss, from, direction) {
  try {
    const fireball = boss.dimension.spawnEntity("minecraft:small_fireball", from);
    const projectile = fireball.getComponent("minecraft:projectile");
    projectile.owner = boss;
    projectile.shoot({ x: direction.x * 1.2, y: direction.y * 1.2, z: direction.z * 1.2 });
  } catch {
    // Unloaded area.
  }
}

function normalize(v) {
  const d = Math.hypot(v.x, v.y, v.z) || 1;
  return { x: v.x / d, y: v.y / d, z: v.z / d };
}

function rotateY(v, angle) {
  const c = Math.cos(angle);
  const s = Math.sin(angle);
  return { x: v.x * c + v.z * s, y: v.y, z: -v.x * s + v.z * c };
}

function fireTick(boss, s) {
  const t = target(boss);
  const head = boss.getHeadLocation();
  if (due(boss, s, 50, 0) && t) {
    // Fireball volley
    const aim = normalize({ x: t.location.x - head.x, y: t.getHeadLocation().y - head.y, z: t.location.z - head.z });
    const spread = phaseTwo(boss) ? 2 : 1;
    for (let i = -spread; i <= spread; i++) shootFireball(boss, { x: head.x, y: head.y - 0.5, z: head.z }, rotateY(aim, i * 0.15));
    boss.dimension.playSound("mob.blaze.shoot", boss.location, { volume: 2, pitch: 0.6 });
  }
  if (due(boss, s, 100, 25)) {
    // Flame Nova
    particles(boss.dimension, "minecraft:basic_flame_particle", { ...boss.location, y: boss.location.y + 1 }, 120, { x: 4, y: 1, z: 4 });
    boss.dimension.playSound("mob.blaze.breathe", boss.location, { volume: 3, pitch: 0.5 });
    for (const p of playersNear(boss, 8)) {
      hurt(p, boss, 8);
      p.setOnFire(6, true);
    }
  }
  if (due(boss, s, 140, 70)) {
    // Fireball Rain
    for (const p of playersNear(boss, 24)) {
      for (let i = 0; i < 6; i++) {
        const at = { x: p.location.x + Math.random() * 6 - 3, y: p.location.y + 8, z: p.location.z + Math.random() * 6 - 3 };
        shootFireball(boss, at, { x: 0, y: -1, z: 0 });
      }
    }
    boss.dimension.playSound("mob.ghast.fireball", boss.location, { volume: 2, pitch: 0.5 });
  }
  if (due(boss, s, 180, 120)) {
    // Fire Pools
    for (const p of playersNear(boss, 24)) {
      for (let i = 0; i < 6; i++) {
        const x = Math.floor(p.location.x) + Math.floor(Math.random() * 5) - 2;
        const y = Math.floor(p.location.y);
        const z = Math.floor(p.location.z) + Math.floor(Math.random() * 5) - 2;
        try {
          const block = boss.dimension.getBlock({ x, y, z });
          const below = boss.dimension.getBlock({ x, y: y - 1, z });
          if (block?.isAir && below?.isSolid) block.setType("minecraft:fire");
        } catch {
          // Unloaded.
        }
      }
    }
  }
}

function windTick(boss, s) {
  if (due(boss, s, 120, 0)) {
    // Gale
    boss.dimension.spawnParticle("minecraft:breeze_wind_explosion_emitter", { ...boss.location, y: boss.location.y + 1 });
    boss.dimension.playSound("wind_charge.burst", boss.location, { volume: 3, pitch: 0.6 });
    for (const p of playersNear(boss, 10)) {
      const away = horizontal(boss.location, p.location, 1.8);
      push(p, away.x, 1.3, away.z);
      hurt(p, boss, 6);
    }
  }
  if (due(boss, s, 200, 100)) {
    // Vortex
    boss.dimension.playSound("mob.breeze.inhale", boss.location, { volume: 3, pitch: 0.5 });
    for (const p of playersNear(boss, 18)) {
      const pull = horizontal(p.location, boss.location, 1.3);
      push(p, pull.x, 0.4, pull.z);
      particles(p.dimension, "minecraft:knockback_roar_particle", { ...p.location, y: p.location.y + 1 }, 3, { x: 0.3, y: 0.5, z: 0.3 });
    }
  }
  if (due(boss, s, 160, 50)) {
    // Tornado
    boss.dimension.playSound("mob.breeze.charge", boss.location, { volume: 3, pitch: 0.5 });
    for (let i = 0; i < 12; i++) {
      particles(boss.dimension, "minecraft:white_smoke_particle", { ...boss.location, y: boss.location.y + i * 0.6 }, 4, { x: 0.3 + i * 0.15, y: 0.1, z: 0.3 + i * 0.15 });
    }
    for (const p of playersNear(boss, 16)) {
      const out = horizontal(boss.location, p.location, 1);
      push(p, -out.z * 2.2 + out.x * 0.8, 0.9, out.x * 2.2 + out.z * 0.8);
      hurt(p, boss, 4);
    }
  }
}

function waterTick(boss, s) {
  if (due(boss, s, 140, 0)) {
    // Whirlpool
    boss.dimension.playSound("mob.elderguardian.curse", boss.location, { volume: 2, pitch: 0.7 });
    for (const p of playersNear(boss, 16)) {
      const pull = horizontal(p.location, boss.location, 1.1);
      push(p, pull.x, (boss.location.y - p.location.y) * 0.05, pull.z);
      hurt(p, boss, 7, EntityDamageCause.magic);
      p.addEffect("slowness", 60, { amplifier: 1 });
      particles(p.dimension, "minecraft:bubble_column_up_particle", p.location, 15, { x: 0.5, y: 1, z: 0.5 });
    }
  }
  if (due(boss, s, 180, 90)) {
    // Undertow
    boss.dimension.playSound("mob.glow_squid.ink_squirt", boss.location, { volume: 2, pitch: 0.5 });
    for (const p of playersNear(boss, 20)) {
      push(p, 0, -0.9, 0);
      p.addEffect("blindness", 60);
      hurt(p, boss, 4, EntityDamageCause.magic);
      particles(p.dimension, "minecraft:ink_emitter", p.getHeadLocation(), 1, { x: 0, y: 0, z: 0 });
    }
  }
  if (due(boss, s, 300, 150) && target(boss)) {
    summon(boss, "minecraft:guardian", Math.max(0, Math.min(2, 5 - countNear(boss, "minecraft:guardian", 24))));
  }
}

const RING_INNER = 6;
const RING_OUTER = 12;

function strikeAt(boss, spot, damage, radius) {
  boss.dimension.spawnParticle(`${NS}:lightning`, spot);
  boss.dimension.playSound("ambient.weather.lightning.impact", spot, { volume: 1.5 });
  for (const p of playersNear(boss, 48)) {
    if (Math.hypot(p.location.x - spot.x, p.location.y - spot.y, p.location.z - spot.z) <= radius) {
      hurt(p, boss, damage, EntityDamageCause.lightning);
    }
  }
}

function ringParticles(boss, center) {
  for (let i = 0; i < 48; i++) {
    const a = (i / 48) * Math.PI * 2;
    for (const r of [RING_INNER, RING_OUTER, (RING_INNER + RING_OUTER) / 2]) {
      try {
        boss.dimension.spawnParticle("minecraft:electric_spark_particle", { x: center.x + Math.cos(a) * r, y: center.y + 0.2, z: center.z + Math.sin(a) * r });
      } catch {
        // Unloaded.
      }
    }
  }
}

function lightningTick(boss, s) {
  const t = target(boss);
  if (due(boss, s, 40, 0) && t) strike(t, boss, 10);
  if (due(boss, s, 160, 80)) {
    // Chain lightning
    for (const p of playersNear(boss, 16)) strike(p, boss, 8);
  }
  if (due(boss, s, 120, 60) && t) {
    // Barrage: bolts land where the target was standing.
    for (let i = 1; i <= 3; i++) {
      schedule(s, i * 10, () => {
        const current = target(boss);
        if (!current) return;
        const spot = { ...current.location };
        particles(boss.dimension, "minecraft:electric_spark_particle", { ...spot, y: spot.y + 0.1 }, 20, { x: 0.6, y: 0, z: 0.6 });
        schedule(s, 10, () => strikeAt(boss, spot, 10, 1.5));
      });
    }
  }
  if (due(boss, s, 200, 100)) {
    // Lightning Ring: stand close to the boss or far away.
    const center = { ...boss.location };
    for (let i = 0; i < 6; i++) schedule(s, i * 5, () => ringParticles(boss, center));
    schedule(s, 30, () => {
      for (const p of playersNear(boss, RING_OUTER + 1)) {
        const distance = Math.hypot(p.location.x - center.x, p.location.z - center.z);
        if (distance >= RING_INNER && distance <= RING_OUTER) strike(p, boss, 12);
      }
      boss.dimension.playSound("ambient.weather.thunder", boss.location, { volume: 3 });
    });
  }
  if (due(boss, s, 300, 150) && t) {
    summon(boss, `${NS}:spark`, 2);
    boss.dimension.playSound("mob.evocation_illager.prepare_summon", boss.location, { volume: 2, pitch: 1.2 });
  }
}

function earthTick(boss, s) {
  if (due(boss, s, 120, 0) && boss.isOnGround) {
    // Earthquake
    boss.dimension.playSound("mob.ravager.roar", boss.location, { volume: 3, pitch: 0.6 });
    particles(boss.dimension, "minecraft:huge_explosion_lab_misc_emitter", boss.location, 6, { x: 5, y: 0.2, z: 5 });
    for (const p of playersNear(boss, 10)) {
      if (!p.isOnGround) continue;
      hurt(p, boss, 8);
      p.addEffect("slowness", 60, { amplifier: 1 });
      push(p, 0, 0.6, 0);
    }
  }
  if (due(boss, s, 200, 100)) {
    // Stone Skin
    boss.addEffect("resistance", 100, { amplifier: 1 });
    boss.dimension.playSound("dig.stone", boss.location, { volume: 3, pitch: 0.5 });
  }
  const t = target(boss);
  if (due(boss, s, 100, 50) && t && Math.hypot(t.location.x - boss.location.x, t.location.z - boss.location.z) > 4) {
    // Charge
    const dir = horizontal(boss.location, t.location, 1.6);
    boss.applyImpulse({ x: dir.x, y: 0.3, z: dir.z });
    s.chargeTicks = 15;
    s.chargeHit = false;
    boss.dimension.playSound("mob.ravager.stun", boss.location, { volume: 3, pitch: 0.5 });
  }
  if (s.chargeTicks > 0) {
    s.chargeTicks--;
    if (!s.chargeHit) {
      for (const p of playersNear(boss, 3.75)) {
        s.chargeHit = true;
        hurt(p, boss, 14);
        const away = horizontal(boss.location, p.location, 2);
        push(p, away.x, 0.6, away.z);
      }
    }
  }
  if (due(boss, s, 160, 80)) {
    // Stone Spikes: cracks under every player, spikes a second later.
    for (const p of playersNear(boss, 16)) {
      const spot = { ...p.location };
      particles(boss.dimension, "minecraft:falling_dust_gravel_particle", { ...spot, y: spot.y + 0.1 }, 20, { x: 0.6, y: 0, z: 0.6 });
      schedule(s, 20, () => {
        particles(boss.dimension, "minecraft:falling_dust_gravel_particle", { ...spot, y: spot.y + 0.5 }, 30, { x: 0.3, y: 1, z: 0.3 });
        boss.dimension.playSound("drip.lava.pointed_dripstone", spot, { volume: 2, pitch: 0.6 });
        for (const hit of playersNear(boss, 40)) {
          if (Math.hypot(hit.location.x - spot.x, hit.location.y - spot.y, hit.location.z - spot.z) <= 1.5) {
            hurt(hit, boss, 10);
            push(hit, 0, 1.0, 0);
          }
        }
      });
    }
  }
}

const ATTACKS = { fire: fireTick, wind: windTick, water: waterTick, lightning: lightningTick, earth: earthTick };

function enrage(boss, element) {
  boss.setDynamicProperty(PHASE_PROP, true);
  boss.dimension.playSound("mob.enderdragon.growl", boss.location, { volume: 3, pitch: 0.8 });
  boss.dimension.spawnParticle("minecraft:huge_explosion_emitter", boss.location);
  for (const p of playersNear(boss, COMBAT_RANGE)) {
    p.onScreenDisplay.setActionBar(`${ELEMENT_COLORS[element]}${BOSS_NAMES[element]} is enraged!`);
  }
  if (element === "fire") summon(boss, "minecraft:blaze", 2);
  if (element === "wind") {
    summon(boss, "minecraft:breeze", 2);
    boss.addEffect("speed", 20000000, { amplifier: 1, showParticles: false });
  }
  if (element === "water") {
    summon(boss, "minecraft:guardian", 3);
    boss.addEffect("speed", 20000000, { amplifier: 1, showParticles: false });
  }
  if (element === "lightning") {
    summon(boss, `${NS}:spark`, 3);
    summon(boss, `${NS}:storm_golem`, 1);
    boss.addEffect("speed", 20000000, { amplifier: 1, showParticles: false });
  }
  if (element === "earth") {
    summon(boss, "minecraft:silverfish", 4);
    boss.addEffect("resistance", 20000000, { amplifier: 0, showParticles: false });
    boss.addEffect("speed", 20000000, { amplifier: 0, showParticles: false });
  }
}

function tickBoss(boss) {
  const element = elementOf(boss);
  if (!element) return;
  const s = stateOf(boss);
  s.ticks++;

  if (s.scheduled.length) {
    const ready = s.scheduled.filter((x) => x.due <= s.ticks);
    s.scheduled = s.scheduled.filter((x) => x.due > s.ticks);
    for (const x of ready) {
      try {
        if (boss.isValid) x.run();
      } catch {
        // A scheduled attack lost its target.
      }
    }
  }

  // Stay at the temple.
  const home = boss.getDynamicProperty(HOME_PROP);
  if (home) {
    const h = JSON.parse(home);
    if (Math.hypot(boss.location.x - h.x, boss.location.y - h.y, boss.location.z - h.z) > LEASH_RANGE) {
      particles(boss.dimension, "minecraft:portal_reverse_particle", boss.location, 20, { x: 0.5, y: 1, z: 0.5 });
      boss.teleport(h);
    }
  }

  const health = boss.getComponent("minecraft:health");
  if (health && s.ticks % 20 === 0 && health.currentValue < health.effectiveMax && playersNear(boss, COMBAT_RANGE).length === 0) {
    health.setCurrentValue(Math.min(health.effectiveMax, health.currentValue + 2));
  }
  if (health && !phaseTwo(boss) && health.currentValue <= health.effectiveMax / 2) enrage(boss, element);

  ATTACKS[element](boss, s);
}

// ---------------------------------------------------------------- temple cores

function trySpawnFromCores() {
  for (const id of world.getDynamicPropertyIds()) {
    if (!id.startsWith(CORE_PREFIX)) continue;
    // elementals:core:<dimension id with a colon>:x:y:z
    const parts = id.slice(CORE_PREFIX.length).split(":");
    const [z, y, x] = [Number(parts.pop()), Number(parts.pop()), Number(parts.pop())];
    const dimension = world.getDimension(parts.join(":"));
    const location = { x, y, z };
    if (!dimension.isChunkLoaded(location)) continue;
    const near = dimension.getPlayers({ location, maxDistance: SPAWN_RANGE, excludeGameModes: [GameMode.Spectator] });
    if (!near.length) continue;
    const block = dimension.getBlock(location);
    const element = block?.typeId?.startsWith(`${NS}:`) && block.typeId.endsWith("_temple_core") ? block.typeId.slice(NS.length + 1, -12) : undefined;
    const templeKey = world.getDynamicProperty(id);
    world.setDynamicProperty(id, undefined);
    if (!element) continue;
    try {
      const boss = dimension.spawnEntity(bossId(element), { x: x + 0.5, y: y + 1, z: z + 0.5 });
      boss.nameTag = BOSS_NAMES[element];
      boss.setDynamicProperty(TEMPLE_PROP, templeKey);
      boss.setDynamicProperty(HOME_PROP, JSON.stringify({ x: x + 0.5, y: y + 1, z: z + 0.5 }));
      dimension.playSound("mob.wither.spawn", location, { volume: 2 });
      for (const p of near) p.onScreenDisplay.setTitle(`${ELEMENT_COLORS[element]}${BOSS_NAMES[element]}`, { subtitle: "§7guardian of the temple", fadeInDuration: 10, stayDuration: 40, fadeOutDuration: 20 });
    } catch {
      // Spawning failed (Peaceful difficulty): try again later.
      world.setDynamicProperty(id, templeKey);
    }
  }
}

// ---------------------------------------------------------------- registration

export function registerBosses() {
  system.runInterval(trySpawnFromCores, 20);

  system.runInterval(() => {
    for (const dimId of DIMENSIONS) {
      let bosses;
      try {
        bosses = world.getDimension(dimId).getEntities({ families: [BOSS_FAMILY] });
      } catch {
        continue;
      }
      for (const boss of bosses) {
        try {
          tickBoss(boss);
        } catch {
          // The boss was removed during its tick.
        }
      }
    }
  }, 1);

  world.afterEvents.entityDie.subscribe(({ deadEntity }) => {
    const element = elementOf(deadEntity);
    if (!element) return;
    states.delete(deadEntity.id);
    const count = element === "earth" ? 3 : 1;
    const drop = deadEntity.dimension.spawnItem(new ItemStack(elementBlockId(element), count), deadEntity.location);
    drop.addTag("elementals_boss_drop");
    markCleared(deadEntity.getDynamicProperty(TEMPLE_PROP));
    for (const p of deadEntity.dimension.getPlayers({ location: deadEntity.location, maxDistance: 48 })) {
      p.onScreenDisplay.setTitle(`${ELEMENT_COLORS[element]}${BOSS_NAMES[element]} defeated`, { fadeInDuration: 10, stayDuration: 40, fadeOutDuration: 20 });
    }
  });

  world.afterEvents.entityRemove.subscribe(({ removedEntityId }) => states.delete(removedEntityId));
}
