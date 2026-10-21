import { system, world } from "@minecraft/server";
import { ELEMENTS, NS } from "./constants.js";

/** Runtime ability state per player. Cooldowns reset when the world is reloaded. */
const players = new Map();

export function data(player) {
  let d = players.get(player.id);
  if (!d) {
    d = {
      cooldowns: new Map(),
      // Fire Sword
      fireDamageActive: false,
      fireDamageStacks: 0,
      fireArmorActive: false,
      fireArmorStacks: 0,
      // Wind Mace
      maceHighlightUntil: 0,
      maceHighlightShown: false,
      maceBonus: false,
      noFall: false,
      leftGround: false,
      launchTick: 0,
      peakY: undefined,
      smashImpactY: undefined,
      smashTick: 0,
      // Water Trident
      tridentStrikes: 0,
      tridentPowerUntil: 0,
      // Lightning Bow
      bowDamageUntil: 0,
      bowLightningUntil: 0,
      bowArmorUntil: 0,
      // Earth Armor
      earthHealUntil: 0,
      // Drawing a bow or trident
      useStartTick: 0,
      // Action bar message shown next to the element slot
      message: "",
      messageUntil: 0,
    };
    players.set(player.id, d);
  }
  return d;
}

export function forget(playerId) {
  players.delete(playerId);
}

export function now() {
  return system.currentTick;
}

export function cooldownLeft(player, key) {
  return Math.max(0, (data(player).cooldowns.get(key) ?? 0) - now());
}

export function startCooldown(player, key, ticks) {
  data(player).cooldowns.set(key, now() + ticks);
}

export function allCooldownKeys() {
  const keys = [];
  for (const element of ELEMENTS) {
    keys.push([`${element}_1`, 20 * 20], [`${element}_2`, 20 * 20], [`${element}_potion`, 40 * 20]);
  }
  return keys;
}

// ---------------------------------------------------------------- element (saved on the player)

const ELEMENT_KEY = `${NS}:element`;

export function getElement(player) {
  const value = player.getDynamicProperty(ELEMENT_KEY);
  return ELEMENTS.includes(value) ? value : undefined;
}

export function setElement(player, element) {
  player.setDynamicProperty(ELEMENT_KEY, element);
}

// ---------------------------------------------------------------- messages next to the element slot

export function tell(player, text, ticks = 50) {
  const d = data(player);
  d.message = text;
  d.messageUntil = now() + ticks;
}

export function worldFlag(key) {
  return world.getDynamicProperty(`${NS}:${key}`);
}

export function setWorldFlag(key, value) {
  world.setDynamicProperty(`${NS}:${key}`, value);
}
