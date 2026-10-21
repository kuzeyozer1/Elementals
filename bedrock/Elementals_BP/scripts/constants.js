// Shared ids and tuning values for the Elementals add-on.

export const NS = "elementals";
export const ELEMENTS = ["fire", "wind", "water", "lightning", "earth"];

export const ELEMENT_NAMES = { fire: "Fire", wind: "Wind", water: "Water", lightning: "Lightning", earth: "Earth" };
export const ELEMENT_COLORS = { fire: "§c", wind: "§f", water: "§9", lightning: "§e", earth: "§a" };

/** Font glyphs (RP font/glyph_E1.png): the element slot shown above the hotbar. */
export const SLOT_GLYPHS = {
  none: "",
  fire: "",
  wind: "",
  water: "",
  lightning: "",
  earth: "",
};

export const ITEMS = {
  fireSword: `${NS}:fire_sword`,
  windMace: `${NS}:wind_mace`,
  waterTrident: `${NS}:water_trident`,
  lightningBow: `${NS}:lightning_bow`,
  earthHelmet: `${NS}:earth_helmet`,
  earthChestplate: `${NS}:earth_chestplate`,
  earthLeggings: `${NS}:earth_leggings`,
  earthBoots: `${NS}:earth_boots`,
  flintAndCopper: `${NS}:flint_and_copper`,
  templeCompass: `${NS}:temple_compass`,
};

export const WEAPON_ELEMENT = {
  [ITEMS.fireSword]: "fire",
  [ITEMS.windMace]: "wind",
  [ITEMS.waterTrident]: "water",
  [ITEMS.lightningBow]: "lightning",
};

export const WEAPON_NAMES = { fire: "Fire Sword", wind: "Wind Mace", water: "Water Trident", lightning: "Lightning Bow", earth: "Earth Armor" };

export function potionId(element) {
  return `${NS}:${element}_potion`;
}

export function elementBlockId(element) {
  return `${NS}:${element}_block`;
}

export const ABILITY_COOLDOWN = 20 * 20;
export const POTION_COOLDOWN = 40 * 20;
