import { EntityDamageCause, EquipmentSlot, ItemStack, MolangVariableMap, system, world } from "@minecraft/server";
import {
  ABILITY_COOLDOWN,
  ELEMENT_COLORS,
  ELEMENT_NAMES,
  ITEMS,
  NS,
  POTION_COOLDOWN,
  WEAPON_ELEMENT,
  WEAPON_NAMES,
  potionId,
} from "./constants.js";
import { cooldownLeft, data, getElement, now, setElement, startCooldown, tell } from "./state.js";

const MACE_HIGHLIGHT_TICKS = 30 * 20;
const ARMOR_SLOTS = [EquipmentSlot.Head, EquipmentSlot.Chest, EquipmentSlot.Legs, EquipmentSlot.Feet];
const TRIDENT_PROJECTILE = `${NS}:water_trident_projectile`;
const BOW_ARROW_FLAG = `${NS}:lightning_bow`;

// ---------------------------------------------------------------- helpers

function heldItem(player) {
  try {
    return player.getComponent("minecraft:equippable")?.getEquipment(EquipmentSlot.Mainhand);
  } catch {
    return undefined;
  }
}

function equipment(entity, slot) {
  try {
    return entity.getComponent("minecraft:equippable")?.getEquipment(slot);
  } catch {
    return undefined;
  }
}

export function hasFullEarthArmor(entity) {
  return (
    equipment(entity, EquipmentSlot.Head)?.typeId === ITEMS.earthHelmet &&
    equipment(entity, EquipmentSlot.Chest)?.typeId === ITEMS.earthChestplate &&
    equipment(entity, EquipmentSlot.Legs)?.typeId === ITEMS.earthLeggings &&
    equipment(entity, EquipmentSlot.Feet)?.typeId === ITEMS.earthBoots
  );
}

/** Adds durability damage to each worn armor piece. Only players expose their armor to scripts. */
function damageArmor(entity, amount) {
  const equippable = entity.getComponent("minecraft:equippable");
  if (!equippable) return;
  for (const slot of ARMOR_SLOTS) {
    const stack = equippable.getEquipment(slot);
    const durability = stack?.getComponent("minecraft:durability");
    if (!durability) continue;
    if (durability.damage + amount >= durability.maxDurability) {
      equippable.setEquipment(slot, undefined);
      entity.dimension.playSound("random.break", entity.location);
    } else {
      durability.damage += amount;
      equippable.setEquipment(slot, stack);
    }
  }
}

/** Repairs 25% of each worn armor piece's max durability. */
function repairArmor(player) {
  const equippable = player.getComponent("minecraft:equippable");
  for (const slot of ARMOR_SLOTS) {
    const stack = equippable.getEquipment(slot);
    const durability = stack?.getComponent("minecraft:durability");
    if (!durability) continue;
    durability.damage = Math.max(0, durability.damage - Math.floor(durability.maxDurability / 4));
    equippable.setEquipment(slot, stack);
  }
}

/** Upward speed (blocks per tick) that makes the top of a jump about `blocks` high. */
function launchVelocity(blocks) {
  for (let v = 0; v < 10; v += 0.01) {
    let y = 0;
    let vy = v;
    while (vy > 0) {
      y += vy;
      vy = (vy - 0.08) * 0.98;
    }
    if (y >= blocks) return v;
  }
  return 10;
}

function launch(player, blocks) {
  const d = data(player);
  player.applyKnockback({ x: 0, z: 0 }, launchVelocity(blocks));
  d.noFall = true;
  d.leftGround = false;
  d.launchTick = now();
  d.peakY = undefined;
  player.dimension.playSound("mob.breeze.jump", player.location);
}

/** A harmless lightning flash on a target. */
function lightningFlash(target) {
  if (!target.isValid) return;
  const { x, y, z } = target.location;
  target.dimension.spawnParticle(`${NS}:lightning`, target.location);
  // Vanilla sparks as well, so the strike always shows.
  for (let i = 0; i < 12; i++) {
    target.dimension.spawnParticle("minecraft:electric_spark_particle", { x: x + Math.random() - 0.5, y: y + Math.random() * 2, z: z + Math.random() - 0.5 });
  }
  target.dimension.playSound("ambient.weather.thunder", target.location, { volume: 0.8, pitch: 1.4 });
  target.dimension.playSound("ambient.weather.lightning.impact", target.location, { volume: 1.5 });
}

/** A lightning flash on a target, then the given damage from its owner. */
export function strike(target, attacker, damage) {
  if (!target.isValid) return;
  lightningFlash(target);
  try {
    target.applyDamage(damage, { cause: EntityDamageCause.lightning, damagingEntity: attacker?.isValid ? attacker : undefined });
  } catch {
    // The target may have died or been removed meanwhile.
  }
}

function windBurst(player) {
  player.applyKnockback({ x: 0, z: 0 }, 1.25);
  player.dimension.spawnParticle("minecraft:wind_explosion_emitter", player.location);
  player.dimension.playSound("wind_charge.burst", player.location);
}

/** Vanilla mace smash bonus for a fall of `fall` blocks. */
function smashBonus(fall) {
  if (fall <= 3) return 4 * fall;
  if (fall <= 8) return 12 + 2 * (fall - 3);
  return 22 + fall - 8;
}

function fallDistance(player) {
  const d = data(player);
  return d.peakY === undefined ? 0 : Math.max(0, d.peakY - player.location.y);
}

// ---------------------------------------------------------------- activation (from /elementals ability ...)

function fail(player, text) {
  tell(player, `§c${text}`);
}

function success(player, element, text) {
  tell(player, `${ELEMENT_COLORS[element]}${text}`);
  player.playSound("beacon.power", { pitch: 1.4, volume: 0.6 });
}

function checkCooldown(player, key, name) {
  const left = cooldownLeft(player, key);
  if (left > 0) {
    fail(player, `${name} is on cooldown: ${Math.ceil(left / 20)}s left`);
    return false;
  }
  return true;
}

const DESCRIPTIONS = {
  fire: ["damage stacking active until you get hit", "armor shredding active until you get hit"],
  wind: ["launched!", "highlighting players for 30 seconds"],
  water: ["your next 3 thrown hits strike lightning", "15 damage for 5 seconds"],
  lightning: ["+4 damage for 5 seconds", "lightning arrows for 10 seconds"],
  earth: ["armor repaired", "damage heals you for 3 seconds"],
};

export function weaponAbility(player, ability) {
  const element = WEAPON_ELEMENT[heldItem(player)?.typeId];
  if (!element) {
    fail(player, "Hold the Fire Sword, Wind Mace, Water Trident or Lightning Bow in your main hand.");
    return;
  }
  const key = `${element}_${ability}`;
  if (!checkCooldown(player, key, `${WEAPON_NAMES[element]} ability ${ability}`)) return;

  const d = data(player);
  const t = now();
  if (element === "fire") {
    if (ability === 1) {
      d.fireDamageActive = true;
      d.fireDamageStacks = 0;
    } else {
      d.fireArmorActive = true;
      d.fireArmorStacks = 0;
    }
  } else if (element === "wind") {
    if (ability === 1) launch(player, 25);
    else d.maceHighlightUntil = t + MACE_HIGHLIGHT_TICKS;
  } else if (element === "water") {
    if (ability === 1) d.tridentStrikes = 3;
    else d.tridentPowerUntil = t + 5 * 20;
  } else if (element === "lightning") {
    if (ability === 1) d.bowDamageUntil = t + 5 * 20;
    else d.bowLightningUntil = t + 10 * 20;
  }
  startCooldown(player, key, ABILITY_COOLDOWN);
  success(player, element, `${WEAPON_NAMES[element]}: ${DESCRIPTIONS[element][ability - 1]}`);
}

export function weaponPotionAbility(player) {
  const element = WEAPON_ELEMENT[heldItem(player)?.typeId];
  if (!element) {
    fail(player, "Hold the Fire Sword, Wind Mace, Water Trident or Lightning Bow in your main hand.");
    return;
  }
  if (getElement(player) !== element) {
    fail(player, `You need to drink the ${ELEMENT_NAMES[element]} Potion to use this ability.`);
    return;
  }
  const key = `${element}_potion`;
  if (!checkCooldown(player, key, `${WEAPON_NAMES[element]} potion ability`)) return;

  const d = data(player);
  const t = now();
  if (element === "fire") {
    d.fireDamageActive = true;
    d.fireDamageStacks = 0;
    d.fireArmorActive = true;
    d.fireArmorStacks = 0;
    player.addEffect("strength", 60 * 20, { amplifier: 2, showParticles: true });
  } else if (element === "wind") {
    launch(player, 30);
    d.maceHighlightUntil = t + MACE_HIGHLIGHT_TICKS;
    d.maceBonus = true;
  } else if (element === "water") {
    d.tridentStrikes = 3;
    d.tridentPowerUntil = t + 5 * 20;
    for (const target of player.dimension.getEntities({ location: player.location, maxDistance: 20, excludeTypes: ["minecraft:item", "minecraft:xp_orb", TRIDENT_PROJECTILE] })) {
      if (target.id !== player.id && target.getComponent("minecraft:health")) {
        strike(target, player, 8);
      }
    }
  } else if (element === "lightning") {
    d.bowDamageUntil = t + 5 * 20;
    d.bowLightningUntil = t + 10 * 20;
    d.bowArmorUntil = t + 7 * 20;
  }
  startCooldown(player, key, POTION_COOLDOWN);
  success(player, element, `${WEAPON_NAMES[element]}: potion ability activated!`);
}

export function armorAbility(player, ability) {
  if (!hasFullEarthArmor(player)) {
    fail(player, "You must wear the full Earth Armor set.");
    return;
  }
  const key = `earth_${ability}`;
  if (!checkCooldown(player, key, `Earth Armor ability ${ability}`)) return;
  if (ability === 1) repairArmor(player);
  else data(player).earthHealUntil = now() + 3 * 20;
  startCooldown(player, key, ABILITY_COOLDOWN);
  success(player, "earth", `Earth Armor: ${DESCRIPTIONS.earth[ability - 1]}`);
}

export function armorPotionAbility(player) {
  if (!hasFullEarthArmor(player)) {
    fail(player, "You must wear the full Earth Armor set.");
    return;
  }
  if (getElement(player) !== "earth") {
    fail(player, "You need to drink the Earth Potion to use this ability.");
    return;
  }
  if (!checkCooldown(player, "earth_potion", "Earth Armor potion ability")) return;
  // Health Boost I is 2 extra hearts.
  player.addEffect("health_boost", 30 * 20, { amplifier: 0, showParticles: true });
  system.run(() => {
    const health = player.getComponent("minecraft:health");
    health?.setCurrentValue(health.effectiveMax);
  });
  repairArmor(player);
  startCooldown(player, "earth_potion", POTION_COOLDOWN);
  success(player, "earth", "Earth Armor: potion ability activated!");
}

// ---------------------------------------------------------------- damage

function onPlayerHit(player) {
  const d = data(player);
  if (d.fireDamageActive || d.fireArmorActive) {
    d.fireDamageActive = false;
    d.fireArmorActive = false;
    d.fireDamageStacks = 0;
    d.fireArmorStacks = 0;
    tell(player, "§6You got hit! Fire Sword abilities ended.");
  }
}

/** Every damage event passes through here first, like the Java version's damage mixin. */
function beforeHurt(event) {
  const target = event.hurtEntity;
  const source = event.damageSource;
  const attacker = source.damagingEntity;

  if (target.typeId === "minecraft:player") {
    const d = data(target);
    if (source.cause === EntityDamageCause.fall) {
      if (d.noFall) {
        d.noFall = false;
        event.cancel = true;
        return;
      }
      if (d.smashImpactY !== undefined) {
        // After a mace smash, only the fall from where you bounced counts.
        const fall = d.smashImpactY - target.location.y - 3;
        d.smashImpactY = undefined;
        if (fall <= 0) {
          event.cancel = true;
          return;
        }
        event.damage = Math.min(event.damage, Math.ceil(fall));
      }
    }
    if (now() < d.earthHealUntil && source.cause !== EntityDamageCause.void && source.cause !== EntityDamageCause.selfDestruct && hasFullEarthArmor(target)) {
      const amount = event.damage;
      event.cancel = true;
      system.run(() => {
        const health = target.getComponent("minecraft:health");
        if (health) health.setCurrentValue(Math.min(health.effectiveMax, health.currentValue + amount));
      });
      return;
    }
    if (attacker && attacker.id !== target.id) {
      system.run(() => onPlayerHit(target));
    }
  }

  if (!attacker || attacker.typeId !== "minecraft:player" || attacker.id === target.id) return;
  const player = attacker;
  const d = data(player);
  const t = now();
  const projectile = source.damagingProjectile;
  const melee = !projectile && (source.cause === EntityDamageCause.entityAttack || source.cause === EntityDamageCause.maceSmash);
  const held = heldItem(player)?.typeId;
  let amount = event.damage;

  if (melee && held === ITEMS.fireSword) {
    if (d.fireDamageActive) {
      d.fireDamageStacks = Math.min(d.fireDamageStacks + 1, 10);
      amount += d.fireDamageStacks * 2;
    }
    if (d.fireArmorActive) {
      d.fireArmorStacks = Math.min(d.fireArmorStacks + 1, 10);
      const extra = d.fireArmorStacks * 2;
      system.run(() => target.isValid && damageArmor(target, extra));
    }
  }

  if (melee && held === ITEMS.windMace) {
    const fall = fallDistance(player);
    if (fall > 1.5) {
      // Mace smash with built-in Density V, then Wind Burst II bounces you back up.
      amount += smashBonus(fall) + 2.5 * fall;
      const impactY = player.location.y;
      system.run(() => {
        if (!player.isValid) return;
        d.peakY = undefined;
        d.smashImpactY = impactY;
        d.smashTick = now();
        target.dimension.playSound(fall > 5 ? "mace.heavy_smash_ground" : "mace.smash_ground", target.location);
        windBurst(player);
      });
    }
    if (d.maceBonus) {
      // The potion ability's +3 is used up by the next mace hit; the highlight itself lasts 30 seconds.
      amount += 3;
      d.maceBonus = false;
    }
  }

  const thrownTrident = projectile?.typeId === TRIDENT_PROJECTILE;
  if (thrownTrident || (melee && held === ITEMS.waterTrident)) {
    if (t < d.tridentPowerUntil) amount = Math.max(amount, 15);
    if (thrownTrident && d.tridentStrikes > 0) {
      d.tridentStrikes--;
      // Added to this hit: a separate hit right now would land in the target's invulnerability time.
      amount += 7;
      system.run(() => lightningFlash(target));
    }
  } else if (projectile?.typeId === "minecraft:arrow" && projectile.getDynamicProperty(BOW_ARROW_FLAG)) {
    // Power V equivalent (+5) and the Lightning Bow's own +2.
    amount += 7;
    if (t < d.bowDamageUntil) amount += 4;
    if (t < d.bowLightningUntil) {
      amount += 8;
      system.run(() => lightningFlash(target));
    }
    if (t < d.bowArmorUntil) system.run(() => target.isValid && damageArmor(target, 5));
  }

  event.damage = amount;
}

// ---------------------------------------------------------------- Wind Mace highlights (only the mace user sees them)

const ARMOR_POINTS = {
  leather: [1, 3, 2, 1], chainmail: [2, 5, 4, 1], iron: [2, 6, 5, 2], golden: [2, 5, 3, 1], diamond: [3, 8, 6, 3], netherite: [3, 8, 6, 3],
};

function armorPoints(entity) {
  let points = 0;
  ARMOR_SLOTS.forEach((slot, index) => {
    const id = equipment(entity, slot)?.typeId;
    if (!id) return;
    if (id.startsWith(`${NS}:earth_`)) points += [5, 10, 8, 5][index];
    else if (id === "minecraft:turtle_helmet") points += 2;
    else {
      const material = id.replace("minecraft:", "").split("_")[0];
      points += ARMOR_POINTS[material]?.[index] ?? 0;
    }
  });
  return points;
}

/** Health, armor, Protection, Resistance and totems of the target: what would a mace hit from the attacker's current fall do? */
export function highlightStatus(player, target) {
  const d = data(player);
  const fall = fallDistance(player);
  let raw = 6; // mace damage
  if (fall > 1.5) raw += smashBonus(fall) + 2.5 * fall;
  if (fall > 0 && !player.isOnGround) raw *= 1.5;
  if (d.maceBonus) raw += 3;
  let taken = raw * (1 - Math.min(20, armorPoints(target)) * 0.04);
  taken *= 1 - Math.min(0.8, protectionLevels(target) * 0.04);
  const resistance = target.getEffect("resistance");
  if (resistance) taken *= Math.max(0, 1 - 0.2 * (resistance.amplifier + 1));
  const health = target.getComponent("minecraft:health");
  const totem = [EquipmentSlot.Mainhand, EquipmentSlot.Offhand].some((slot) => equipment(target, slot)?.typeId === "minecraft:totem_of_undying");
  const kills = !!health && taken >= health.currentValue && !totem;

  const perPiece = Math.max(1, Math.floor(raw / 4));
  let anyArmor = false;
  let breaksAll = true;
  for (const slot of ARMOR_SLOTS) {
    const stack = equipment(target, slot);
    if (!stack) continue;
    anyArmor = true;
    const durability = stack.getComponent("minecraft:durability");
    if (!durability || durability.maxDurability - durability.damage > perPiece) breaksAll = false;
  }
  const breaks = anyArmor && breaksAll;
  if (kills && breaks) return HIGHLIGHTS.both;
  if (kills) return HIGHLIGHTS.kill;
  if (breaks) return HIGHLIGHTS.armor;
  return HIGHLIGHTS.damage;
}

const HIGHLIGHTS = {
  both: { color: { red: 0.55, green: 0.27, blue: 0.07 }, text: "§6kill + breaks armor" }, // brown
  kill: { color: { red: 1, green: 0.1, blue: 0.1 }, text: "§cone-hit kill" }, // red
  armor: { color: { red: 0.02, green: 0.02, blue: 0.02 }, text: "§8breaks all armor" }, // black
  damage: { color: { red: 0.2, green: 1, blue: 0.2 }, text: "§adamage only" }, // green
};

function protectionLevels(entity) {
  let levels = 0;
  for (const slot of ARMOR_SLOTS) {
    try {
      levels += equipment(entity, slot)?.getComponent("minecraft:enchantable")?.getEnchantment("protection")?.level ?? 0;
    } catch {
      // Not enchantable.
    }
  }
  return levels;
}

/** Colored marks over the other players' heads, only for the mace user, and the nearest ones listed on the action bar. */
function showHighlights(player) {
  const lines = [];
  for (const target of player.dimension.getPlayers({ location: player.location, maxDistance: 64 })) {
    if (target.id === player.id) continue;
    const status = highlightStatus(player, target);
    const molang = new MolangVariableMap();
    molang.setColorRGB("variable.color", status.color);
    const head = target.getHeadLocation();
    player.spawnParticle(`${NS}:mark`, { x: head.x, y: head.y + 0.9, z: head.z }, molang);
    if (lines.length < 3) lines.push(`§f${target.name}: ${status.text}`);
  }
  if (lines.length) tell(player, lines.join("  "), 6);
}

// ---------------------------------------------------------------- bow and trident

function chargeTicks(player) {
  return now() - data(player).useStartTick;
}

function bowPull(ticks) {
  let f = ticks / 20;
  f = (f * f + f * 2) / 3;
  return Math.min(1, f);
}

function shootLightningBow(player) {
  const pull = bowPull(chargeTicks(player));
  if (pull < 0.1) return;
  const dir = player.getViewDirection();
  const head = player.getHeadLocation();
  const arrow = player.dimension.spawnEntity("minecraft:arrow", { x: head.x + dir.x, y: head.y + dir.y - 0.1, z: head.z + dir.z });
  arrow.setDynamicProperty(BOW_ARROW_FLAG, true);
  const projectile = arrow.getComponent("minecraft:projectile");
  projectile.owner = player;
  const speed = pull * 3;
  projectile.shoot({ x: dir.x * speed, y: dir.y * speed, z: dir.z * speed });
  player.dimension.playSound("random.bow", player.location, { pitch: 1 / (Math.random() * 0.4 + 1.2) + pull * 0.5 });
  damageHeld(player, ITEMS.lightningBow, 1);
}

function throwTrident(player) {
  if (chargeTicks(player) < 10) return;
  const inventory = player.getComponent("minecraft:inventory").container;
  const slot = player.selectedSlotIndex;
  const stack = inventory.getItem(slot);
  if (stack?.typeId !== ITEMS.waterTrident) return;
  const durability = stack.getComponent("minecraft:durability");
  const dir = player.getViewDirection();
  const head = player.getHeadLocation();
  const trident = player.dimension.spawnEntity(TRIDENT_PROJECTILE, { x: head.x + dir.x, y: head.y + dir.y - 0.1, z: head.z + dir.z });
  trident.setDynamicProperty(`${NS}:owner`, player.id);
  trident.setDynamicProperty(`${NS}:damage`, (durability?.damage ?? 0) + 1);
  trident.setDynamicProperty(`${NS}:slot`, slot);
  const projectile = trident.getComponent("minecraft:projectile");
  projectile.owner = player;
  projectile.shoot({ x: dir.x * 2.5, y: dir.y * 2.5, z: dir.z * 2.5 });
  inventory.setItem(slot, undefined);
  player.dimension.playSound("item.trident.throw", player.location);
}

/** Built-in Loyalty: the trident flies back into its owner's inventory. */
function returnTrident(trident) {
  if (!trident.isValid) return;
  const ownerId = trident.getDynamicProperty(`${NS}:owner`);
  const owner = typeof ownerId === "string" ? world.getEntity(ownerId) : undefined;
  const damage = trident.getDynamicProperty(`${NS}:damage`) ?? 0;
  const slot = trident.getDynamicProperty(`${NS}:slot`) ?? 0;
  trident.remove();
  if (!owner || owner.typeId !== "minecraft:player") return;
  const stack = new ItemStack(ITEMS.waterTrident, 1);
  const durability = stack.getComponent("minecraft:durability");
  if (durability) {
    if (damage >= durability.maxDurability) {
      owner.dimension.playSound("random.break", owner.location);
      return;
    }
    durability.damage = damage;
  }
  const inventory = owner.getComponent("minecraft:inventory").container;
  if (!inventory.getItem(slot)) inventory.setItem(slot, stack);
  else if (inventory.emptySlotsCount > 0) inventory.addItem(stack);
  else owner.dimension.spawnItem(stack, owner.location);
  owner.dimension.playSound("item.trident.return", owner.location);
}

function damageHeld(player, itemId, amount) {
  const inventory = player.getComponent("minecraft:inventory").container;
  const slot = player.selectedSlotIndex;
  const stack = inventory.getItem(slot);
  if (stack?.typeId !== itemId) return;
  const durability = stack.getComponent("minecraft:durability");
  if (!durability) return;
  if (durability.damage + amount >= durability.maxDurability) {
    inventory.setItem(slot, undefined);
    player.dimension.playSound("random.break", player.location);
  } else {
    durability.damage += amount;
    inventory.setItem(slot, stack);
  }
}

// ---------------------------------------------------------------- per-tick upkeep

function tick() {
  const t = now();
  for (const player of world.getAllPlayers()) {
    const d = data(player);
    const y = player.location.y;
    if (player.isOnGround || player.isInWater || player.isClimbing) {
      d.peakY = undefined;
      if (d.smashImpactY !== undefined && t - d.smashTick > 10) d.smashImpactY = undefined;
    } else if (d.peakY === undefined || y > d.peakY) {
      d.peakY = y;
    }
    if (d.noFall) {
      // The launch protects the fall that follows it: clear it once the player has been airborne and landed.
      const grounded = player.isOnGround || player.isInWater || player.isClimbing;
      if (!grounded) d.leftGround = true;
      else if (d.leftGround || t - d.launchTick > 20 * 20) d.noFall = false;
    }
    if (t < d.maceHighlightUntil) {
      d.maceHighlightShown = true;
      if (t % 4 === 0) showHighlights(player);
    } else if (d.maceHighlightShown) {
      d.maceHighlightShown = false;
      tell(player, "§fWind Mace: highlight ended.");
    }
  }
}

// ---------------------------------------------------------------- registration

export function registerAbilities() {
  world.beforeEvents.entityHurt.subscribe(beforeHurt);

  world.afterEvents.entityHitEntity.subscribe(({ damagingEntity, hitEntity }) => {
    if (damagingEntity?.typeId === "minecraft:player" && heldItem(damagingEntity)?.typeId === ITEMS.fireSword) {
      // Built-in Fire Aspect II.
      hitEntity.setOnFire(8, true);
    }
  });

  world.afterEvents.itemCompleteUse.subscribe(({ source, itemStack }) => {
    const element = itemStack.typeId.startsWith(`${NS}:`) ? itemStack.typeId.slice(NS.length + 1).replace("_potion", "") : undefined;
    if (element && itemStack.typeId === potionId(element) && source.typeId === "minecraft:player") {
      setElement(source, element);
      tell(source, `${ELEMENT_COLORS[element]}Your element is now ${ELEMENT_NAMES[element]}!`);
    }
  });

  world.afterEvents.itemStartUse.subscribe(({ source, itemStack }) => {
    if (itemStack.typeId === ITEMS.lightningBow || itemStack.typeId === ITEMS.waterTrident) data(source).useStartTick = now();
  });
  // Depending on the item, letting go fires releaseUse, stopUse or both; only the first one counts.
  const release = ({ source, itemStack }) => {
    const d = data(source);
    if (!d.useStartTick) return;
    if (itemStack?.typeId === ITEMS.lightningBow) shootLightningBow(source);
    else if (itemStack?.typeId === ITEMS.waterTrident) throwTrident(source);
    d.useStartTick = 0;
  };
  world.afterEvents.itemReleaseUse.subscribe(release);
  world.afterEvents.itemStopUse.subscribe(release);

  world.afterEvents.projectileHitEntity.subscribe((event) => {
    const projectile = event.projectile;
    if (projectile?.typeId !== TRIDENT_PROJECTILE) return;
    const hit = event.getEntityHit()?.entity;
    const owner = event.source;
    if (hit && hit.isValid && hit.id !== owner?.id) {
      hit.applyDamage(8, { damagingEntity: owner, damagingProjectile: projectile });
    }
    system.runTimeout(() => returnTrident(projectile), 2);
  });
  world.afterEvents.projectileHitBlock.subscribe((event) => {
    const projectile = event.projectile;
    if (projectile?.typeId === TRIDENT_PROJECTILE) {
      system.runTimeout(() => returnTrident(projectile), 20);
    } else if (projectile?.typeId === "minecraft:arrow" && projectile.getDynamicProperty(BOW_ARROW_FLAG)) {
      // Arrows from the Lightning Bow cannot be picked up.
      system.runTimeout(() => projectile.isValid && projectile.remove(), 1);
    }
  });

  system.runInterval(tick, 1);
}
