import { ItemStack, system, world } from "@minecraft/server";
import { ActionFormData, FormCancelationReason } from "@minecraft/server-ui";
import { armorAbility, armorPotionAbility } from "./abilities.js";
import { drain } from "./commands.js";
import { ELEMENT_COLORS, ELEMENT_NAMES, NS, WEAPON_NAMES } from "./constants.js";
import { cooldownLeft, getElement } from "./state.js";
import { nearestTemple } from "./temples.js";

/**
 * The two books. Using one opens it as a form:
 * - the PvP Book is a plain book: one page at a time with Previous and Next;
 * - the Guide Book is interactive: a menu of chapters, live pages (your element, cooldowns, the nearest temple) and buttons.
 * Every player gets a Guide Book the first time they join.
 */
export const BOOKS = { guide: `${NS}:guide_book`, pvp: `${NS}:pvp_book` };
const GOT_GUIDE = `${NS}:got_guide`;

const ICONS = {
  ore: "textures/blocks/elemental_ore",
  stick: "textures/items/elemental_stick",
  potion: "textures/items/fire_potion",
  sword: "textures/items/fire_sword",
  mace: "textures/items/wind_mace",
  trident: "textures/items/water_trident",
  bow: "textures/items/lightning_bow",
  armor: "textures/items/earth_chestplate",
  compass: "textures/items/temple_compass",
  aether: "textures/blocks/sky_crystal",
  storm: "textures/blocks/storm_stone",
  book: "textures/items/book_written",
  commands: "textures/items/book_writable",
  back: "textures/ui/arrow_dark_left_stretch",
};

// ---------------------------------------------------------------- the PvP Book (plain)

const PVP_PAGES = [
  ["Elementals PvP Book", "How to fight with every elemental weapon, and how to beat them.\n\n§oRead it before your next duel.§r"],
  ["§4The Basics", "Abilities 1 and 2 recharge in 20 seconds, potion abilities in 40 seconds. Use them during the fight, not before it.\n\nPotion abilities need that element's potion: pick the element of your main weapon.\n\nYour own lightning never hurts you."],
  ["§6Fire Sword", "Start ability 1 or 2 and keep hitting: +2 per hit, up to +20, but it resets when you get hit.\n\nUse 1 against weak armor and 2 to break netherite fast.\n\nThe potion ability does both plus Strength III: save it for a long combo."],
  ["§3Wind Mace", "Ability 1 throws you 25 blocks up with no fall damage: a free smash every 20 seconds.\n\nTurn on ability 2 before you launch. The markers show what your smash will do:\n§cRed§r = kill. §aGreen§r = damage only. §8Black§r = breaks all armor. §6Brown§r = both.\n\nThe colors change as you fall, so wait for red before you swing."],
  ["§3Wind Mace", "The potion ability launches you 30 blocks, marks everyone and adds +3 to your next mace hit: the strongest opener in the add-on."],
  ["§9Water Trident", "Loyalty brings it back, so keep throwing.\n\nAbility 1: your next 3 thrown hits strike lightning. Ability 2: 15 damage for 5 seconds, so go melee.\n\nThe potion ability strikes everything within 20 blocks: great when they hide or run."],
  ["§6Lightning Bow", "No arrows needed and it hits harder than Power V.\n\nAbility 1 (+4 damage, 5 s) and 2 (lightning, 10 s): start them when your target is in the open.\n\nThe potion ability also breaks armor faster for 7 seconds."],
  ["§2Earth Armor", "More armor than netherite. Wear the full set.\n\nAbility 2 turns damage into healing for 3 seconds: use it when a combo or smash starts.\n\nAbility 1 repairs 25%. The potion ability is your emergency button: full heal and 2 extra hearts."],
  ["§5Counters", "Sword: hit back once to reset its stacks.\nMace: move out from under them or use a shield.\nTrident: get close, it is weak in melee.\nBow: break line of sight.\nEarth Armor: stop hitting for the 3 healing seconds."],
  ["§8Tips", "Watch their hands: the weapon they hold tells you what can come next.\n\nCount cooldowns: after an ability you are safe from it for 20 seconds.\n\nCarry totems: the mace markers count them, but they still save you.\n\nPractice with a friend."],
];

function openPvpPage(player, index) {
  const [title, body] = PVP_PAGES[index];
  const form = new ActionFormData().title(`${title}§r  §8(${index + 1}/${PVP_PAGES.length})`).body(body);
  const buttons = [];
  if (index < PVP_PAGES.length - 1) {
    form.button("Next page >");
    buttons.push(index + 1);
  }
  if (index > 0) {
    form.button("< Previous page");
    buttons.push(index - 1);
  }
  show(player, form, (selection) => openPvpPage(player, buttons[selection]));
}

// ---------------------------------------------------------------- the Guide Book (interactive)

const READY = "§aready§r";

function cooldownText(player, key) {
  const ticks = cooldownLeft(player, key);
  return ticks > 0 ? `§c${Math.ceil(ticks / 20)} s§r` : READY;
}

function elementLine(player) {
  const element = getElement(player);
  return element ? `Your element: ${ELEMENT_COLORS[element]}${ELEMENT_NAMES[element]}§r` : "Your element: §7none yet§r";
}

function templeLine(player) {
  const target = nearestTemple(player);
  if (!target) return "Nearest temple: §7none in this dimension§r";
  const dx = target.x - player.location.x;
  const dz = target.z - player.location.z;
  const direction = (dz < 0 ? "north" : "south") + (Math.abs(dx) > Math.abs(dz) / 2 ? (dx < 0 ? "-west" : "-east") : "");
  return `Nearest temple: §6${Math.round(target.distance)} blocks ${direction}§r`;
}

/** A guide page: text, then its own buttons, then Back. */
function page(player, title, body, actions, back) {
  const form = new ActionFormData().title(title).body(body);
  for (const [label, , icon] of actions) form.button(label, icon);
  form.button("< Back", ICONS.back);
  show(player, form, (selection) => {
    if (selection < actions.length) actions[selection][1]();
    else back();
  });
}

function openGuide(player) {
  const contents = () => openGuide(player);
  const chapters = [
    ["Getting Started", ICONS.ore, () => page(player, "Getting Started",
      "1. Mine §bElemental Ore§r deep underground (best around y -24).\n2. Craft §bElemental Sticks§r and a §6Temple Compass§r from it.\n3. Follow the compass to a temple and defeat its boss for an element block.\n4. Craft that element's weapon or armor and its potion.\n5. Drink the potion to unlock the weapon's potion ability.",
      [], contents)],
    ["Elements", ICONS.potion, () => page(player, "Elements",
      `${elementLine(player)}\n\n§cFire§r: Fire Sword\n§fWind§r: Wind Mace\n§9Water§r: Water Trident\n§eLightning§r: Lightning Bow\n§aEarth§r: Earth Armor\n\nDrinking an element potion sets your element; the slot above your hotbar shows it. It stays through death until you drink another potion. Each weapon's potion ability only works while you have its element.`,
      getElement(player) ? [["Drain my element", () => drain(player), ICONS.potion]] : [], contents)],
    ["Ore and Crafting", "textures/items/fire_ore", () => page(player, "Ore and Crafting",
      "§bElemental Ore§r is found below y 16 in stone and deepslate, most often around y -24, about as common as diamonds. Even more of it is in the Aether.\n\n" +
      "Element blocks (Block of Fire, Wind, Water, Lightning and Earth) drop from the temple bosses. One block crafts into 9 of its element ore, like Fire Ore, and 9 ore craft back into a block.",
      [["All recipes", () => openRecipes(player), ICONS.commands]], contents)],
    ["Recipes", ICONS.stick, () => openRecipes(player)],
    ["Weapons", ICONS.sword, () => openWeapons(player)],
    ["Earth Armor", ICONS.armor, () => openArmor(player)],
    ["Temples and Bosses", ICONS.compass, () => page(player, "Temples and Bosses",
      `${templeLine(player)}\n\nThe Temple Compass points to the nearest temple whose boss is still alive.\n\n` +
      "§6Inferno Lord§r: Fire Temple, in the Nether. Drops 1 Block of Fire.\n§3Tempest§r: Wind Temple, on its own island in the Aether. Drops 1 Block of Wind.\n" +
      "§9Leviathan§r: Water Temple, on the ocean floor. Drops 1 Block of Water.\n§eStorm Caller§r: Lightning Temple, in the Storm Plains. Drops 1 Block of Lightning.\n" +
      "§2Behemoth§r: Earth Temple, on Overworld land. Drops 3 Blocks of Earth.\n\nEach boss spawns once, when a player comes near. It has 150 hearts, heals while nobody fights it, and at half health becomes enraged: faster attacks and helper mobs.",
      [], contents)],
    ["The Aether", ICONS.aether, () => page(player, "The Aether",
      "Build a §eglowstone§r frame shaped like a Nether portal and use a water bucket on it.\n\nIt takes you to floating islands high in the sky (around y 205-250) with skyroot trees, Skyblooms, Sky Crystal, Cloud Sheep and Storm Wisps. A return portal is built for you. Falling below y 170 takes you back down with Slow Falling.\n\nHome of the Wind Temple, with lots of Elemental Ore.",
      [], contents)],
    ["Storm Plains", ICONS.storm, () => page(player, "Storm Plains",
      "The Lightning Dimension of Bedrock. Light a Nether portal frame with §6Flint and Copper§r, or let lightning strike its top obsidian, and it takes you to the nearest Storm Plains.\n\nStorm Soil, Storm Stone and Storm Sand under a never-ending thunderstorm, with Sparks and Storm Golems.\n\nHome of the Lightning Temple.",
      [], contents)],
    ["Commands", ICONS.commands, () => page(player, "Commands",
      "/elementals ability weapon1\n/elementals ability weapon2\n/elementals ability weaponpotion\n§7(the weapon in your main hand)§r\n\n/elementals ability armor1\n/elementals ability armor2\n/elementals ability armorpotion\n\n/elementals drain\n/elementals book guide | pvp",
      [], contents)],
    ["Get the PvP Book", ICONS.book, () => {
      giveBook(player, BOOKS.pvp);
      player.sendMessage("§aYou got the Elementals PvP Book.");
    }],
  ];
  const form = new ActionFormData().title("Elementals Guide").body(`${elementLine(player)}\n${templeLine(player)}\n\nPick a chapter:`);
  for (const [label, icon] of chapters) form.button(label, icon);
  show(player, form, (selection) => chapters[selection][2]());
}

// ---------------------------------------------------------------- recipes

/**
 * A recipe as the book shows it: a 3x3 grid of letters ("-" is an empty slot) and what each letter is.
 * A shapeless recipe can have its items anywhere in the grid; no grid means a furnace recipe.
 */
const ORE = "Elemental Ore (the ore you mine)";
const T = (path) => `textures/${path}`;
const potionRecipe = (id, name, color) => ({
  name: `${name} Potion`, color, icon: T(`items/${id}_potion`), makes: "Makes 1", grid: ["OOO", "OBO", "OOO"], key: { O: `8 ${ORE}`, B: `Block of ${name}` },
});
const RECIPES = [
  { name: "Elemental Stick", color: "§b", icon: T("items/elemental_stick"), makes: "Makes 1", grid: ["-O-", "-O-", "---"], key: { O: ORE } },
  { name: "Temple Compass", color: "§6", icon: T("items/temple_compass"), makes: "Makes 1", grid: ["---", "-O-", "---"], shapeless: true, key: { O: ORE } },
  potionRecipe("fire", "Fire", "§c"),
  potionRecipe("wind", "Wind", "§f"),
  potionRecipe("water", "Water", "§9"),
  potionRecipe("lightning", "Lightning", "§e"),
  potionRecipe("earth", "Earth", "§a"),
  { name: "Fire Sword", color: "§c", icon: T("items/fire_sword"), makes: "Makes 1", grid: ["-B-", "-S-", "---"], key: { B: "Block of Fire", S: "Elemental Stick" } },
  { name: "Wind Mace", color: "§f", icon: T("items/wind_mace"), makes: "Makes 1", grid: ["-B-", "-S-", "---"], key: { B: "Block of Wind", S: "Elemental Stick" } },
  { name: "Water Trident", color: "§9", icon: T("items/water_trident"), makes: "Makes 1", grid: ["WWW", "WBW", "WWW"], key: { W: "Water Ore", B: "Water Bucket" } },
  { name: "Lightning Bow", color: "§e", icon: T("items/lightning_bow"), makes: "Makes 1", grid: ["LLL", "LSL", "LLL"], key: { L: "Lightning Ore", S: "Elemental Stick" } },
  { name: "Earth Helmet", color: "§a", icon: T("items/earth_helmet"), makes: "Makes 1", grid: ["EEE", "E-E", "---"], key: { E: "Earth Ore" } },
  { name: "Earth Chestplate", color: "§a", icon: T("items/earth_chestplate"), makes: "Makes 1", grid: ["E-E", "EEE", "EEE"], key: { E: "Earth Ore" } },
  { name: "Earth Leggings", color: "§a", icon: T("items/earth_leggings"), makes: "Makes 1", grid: ["EEE", "E-E", "E-E"], key: { E: "Earth Ore" } },
  { name: "Earth Boots", color: "§a", icon: T("items/earth_boots"), makes: "Makes 1", grid: ["---", "E-E", "E-E"], key: { E: "Earth Ore" } },
  { name: "Element Block", color: "§d", icon: T("blocks/fire_block"), makes: "Makes 1 block of that element", grid: ["OOO", "OOO", "OOO"], key: { O: "9 of one element ore, like Fire Ore" } },
  { name: "Element Ore", color: "§d", icon: T("items/fire_ore"), makes: "Makes 9 ore of that element", grid: ["---", "-B-", "---"], shapeless: true, key: { B: "1 element block, like Block of Fire" } },
  { name: "Flint and Copper", color: "§6", icon: T("items/flint_and_copper"), makes: "Makes 1 (64 uses)", grid: ["---", "FC-", "---"], shapeless: true, key: { F: "Flint", C: "Copper Ingot" } },
  { name: "Guide Book", color: "§d", icon: ICONS.book, makes: "Makes 1", grid: ["---", "BS-", "---"], shapeless: true, key: { B: "Book", S: "Stick" } },
  { name: "PvP Book", color: "§4", icon: ICONS.book, makes: "Makes 1", grid: ["---", "BO-", "---"], shapeless: true, key: { B: "Book", O: ORE } },
  { name: "Skyroot Planks", color: "§b", icon: T("blocks/skyroot_planks"), makes: "Makes 4", grid: ["---", "-L-", "---"], shapeless: true, key: { L: "Skyroot Log" } },
  { name: "Polished Holystone", color: "§b", icon: T("blocks/polished_holystone"), makes: "Makes 4", grid: ["HH-", "HH-", "---"], key: { H: "Holystone" } },
  { name: "Holystone Bricks", color: "§b", icon: T("blocks/holystone_bricks"), makes: "Makes 4", grid: ["PP-", "PP-", "---"], key: { P: "Polished Holystone" } },
  { name: "Polished Storm Stone", color: "§7", icon: T("blocks/polished_storm_stone"), makes: "Makes 4", grid: ["SS-", "SS-", "---"], key: { S: "Storm Stone" } },
  { name: "Storm Stone Bricks", color: "§7", icon: T("blocks/storm_stone_bricks"), makes: "Makes 4", grid: ["PP-", "PP-", "---"], key: { P: "Polished Storm Stone" } },
  { name: "Sky Glass", color: "§b", icon: T("blocks/sky_glass"), makes: "Makes 8", grid: ["GGG", "GCG", "GGG"], key: { G: "Glass", C: "Sky Crystal" } },
  { name: "Fulgurite Glass", color: "§7", icon: T("blocks/fulgurite_glass"), makes: "Smelt Storm Sand in a furnace" },
];

function openRecipes(player) {
  const form = new ActionFormData().title("Recipes").body("Pick a recipe to see its crafting grid:");
  for (const recipe of RECIPES) form.button(recipe.name, recipe.icon);
  form.button("< Back", ICONS.back);
  show(player, form, (selection) => {
    if (selection >= RECIPES.length) return openGuide(player);
    const recipe = RECIPES[selection];
    let body = "";
    if (recipe.grid) {
      // Letters and "-" are the same width, so the columns line up.
      const cell = (c) => (c === "-" ? "§8[-]§r" : `§8[§r${recipe.color}${c}§8]§r`);
      body += recipe.grid.map((row) => "   " + [...row].map(cell).join(" ")).join("\n") + "\n\n";
      for (const [letter, item] of Object.entries(recipe.key)) body += `${recipe.color}§l${letter}§r = ${item}\n`;
      body += "\n";
    }
    body += `§7${recipe.makes}${recipe.shapeless ? ", items anywhere in the grid" : ""}§r`;
    page(player, `${recipe.color}${recipe.name}`, body, [], () => openRecipes(player));
  });
}

const WEAPONS = [
  ["fire", ICONS.sword, "§6Fire Sword§r: 12 damage, Fire Aspect II.", ["+2 damage per hit (up to +20) until you are hit.", "+2 armor damage per hit (up to +20) until you are hit.", "Both, plus Strength III for 1 minute."]],
  ["wind", ICONS.mace, "§3Wind Mace§r: a mace with Density V and Wind Burst II.", ["Launch 25 blocks up, no fall damage.", "Marks players by what your mace hit would do, for 30 seconds: §cred§r kills, §agreen§r only damages, §8black§r breaks all armor, §6brown§r both.", "Launch 30 blocks, the markers, and +3 damage on your next mace hit."]],
  ["water", ICONS.trident, "§9Water Trident§r: a trident with Loyalty III.", ["Your next 3 thrown hits strike lightning (3.5 hearts).", "15 damage for 5 seconds.", "Both, plus lightning on everything within 20 blocks."]],
  ["lightning", ICONS.bow, "§eLightning Bow§r: needs no arrows, 2 more damage than Power V.", ["+4 damage for 5 seconds.", "Hits strike lightning (4 hearts) for 10 seconds.", "Both, plus 5 armor damage per hit for 7 seconds."]],
];

function openWeapons(player) {
  const form = new ActionFormData().title("Weapons")
    .body("Abilities 1 and 2 recharge in 20 seconds, potion abilities in 40 seconds. Hold the weapon and use /elementals ability weapon1, weapon2 or weaponpotion.\n\nPick a weapon to see its abilities and cooldowns:");
  for (const [element, icon] of WEAPONS) form.button(WEAPON_NAMES[element], icon);
  form.button("< Back", ICONS.back);
  show(player, form, (selection) => {
    if (selection >= WEAPONS.length) return openGuide(player);
    const [element, , about, abilities] = WEAPONS[selection];
    const potion = getElement(player) === element ? cooldownText(player, `${element}_potion`) : `§7needs the ${ELEMENT_NAMES[element]} Potion§r`;
    page(player, WEAPON_NAMES[element],
      `${about}\n\n§l1:§r ${abilities[0]}\n§7Cooldown: ${cooldownText(player, `${element}_1`)}\n\n§l2:§r ${abilities[1]}\n§7Cooldown: ${cooldownText(player, `${element}_2`)}\n\n§lPotion:§r ${abilities[2]}\n§7Cooldown: ${potion}`,
      [], () => openWeapons(player));
  });
}

function openArmor(player) {
  const potion = getElement(player) === "earth" ? cooldownText(player, "earth_potion") : "§7needs the Earth Potion§r";
  page(player, "Earth Armor",
    "More armor than netherite, with netherite toughness and knockback resistance. Wear the full set for the abilities; the buttons below use them right away.\n\n" +
    `§l1:§r repairs 25% of each piece.\n§7Cooldown: ${cooldownText(player, "earth_1")}\n\n§l2:§r damage heals you for 3 seconds.\n§7Cooldown: ${cooldownText(player, "earth_2")}\n\n§lPotion:§r full heal, 25% repair and 2 extra hearts for 30 seconds.\n§7Cooldown: ${potion}`,
    [
      ["Use ability 1", () => armorAbility(player, 1), ICONS.armor],
      ["Use ability 2", () => armorAbility(player, 2), ICONS.armor],
      ["Use potion ability", () => armorPotionAbility(player), ICONS.potion],
    ],
    () => openGuide(player));
}

// ---------------------------------------------------------------- shared

/** Shows a form and calls onSelect with the pressed button; retries while the player is busy (for example in chat). */
function show(player, form, onSelect, tries = 0) {
  form.show(player).then((response) => {
    if (response.canceled) {
      if (response.cancelationReason === FormCancelationReason.UserBusy && tries < 20) {
        system.runTimeout(() => show(player, form, onSelect, tries + 1), 5);
      }
      return;
    }
    onSelect(response.selection);
  });
}

export function giveBook(player, itemId) {
  const inventory = player.getComponent("minecraft:inventory").container;
  const stack = new ItemStack(itemId, 1);
  if (inventory.emptySlotsCount > 0) inventory.addItem(stack);
  else player.dimension.spawnItem(stack, player.location);
}

export function registerBooks() {
  world.afterEvents.itemUse.subscribe(({ source, itemStack }) => {
    if (itemStack.typeId === BOOKS.guide) openGuide(source);
    else if (itemStack.typeId === BOOKS.pvp) openPvpPage(source, 0);
  });
  world.afterEvents.playerSpawn.subscribe(({ player, initialSpawn }) => {
    if (!initialSpawn || player.getDynamicProperty(GOT_GUIDE)) return;
    player.setDynamicProperty(GOT_GUIDE, true);
    giveBook(player, BOOKS.guide);
  });
}
