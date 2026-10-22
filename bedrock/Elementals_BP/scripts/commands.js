import { CommandPermissionLevel, CustomCommandParamType, CustomCommandStatus, ItemStack, system, world } from "@minecraft/server";
import { armorAbility, armorPotionAbility, weaponAbility, weaponPotionAbility } from "./abilities.js";
import { ELEMENT_COLORS, ELEMENT_NAMES, ELEMENTS, ITEMS, NS, potionId } from "./constants.js";
import { BOOKS, giveBook } from "./books.js";
import { allCooldownKeys, data, getElement, now, setElement, tell } from "./state.js";

/**
 * /elementals ability weapon1|weapon2|weaponpotion|armor1|armor2|armorpotion [activate]
 * /elementals drain
 * /elementals book guide|pvp
 * /elementals function resetcooldown|activatecooldown|giveall [player]
 * /elementals function changepotion <element> [player]          (function commands: operators only)
 */
const ABILITIES = {
  weapon1: (p) => weaponAbility(p, 1),
  weapon2: (p) => weaponAbility(p, 2),
  weaponpotion: weaponPotionAbility,
  armor1: (p) => armorAbility(p, 1),
  armor2: (p) => armorAbility(p, 2),
  armorpotion: armorPotionAbility,
};
const FUNCTIONS = ["resetcooldown", "activatecooldown", "changepotion", "giveall"];

function give(player, itemId) {
  const inventory = player.getComponent("minecraft:inventory").container;
  const stack = new ItemStack(itemId, 1);
  if (inventory.emptySlotsCount > 0) inventory.addItem(stack);
  else player.dimension.spawnItem(stack, player.location);
}

export function drain(player) {
  const element = getElement(player);
  if (!element) {
    tell(player, "§cYour element slot is already empty.");
    return;
  }
  setElement(player, undefined);
  give(player, potionId(element));
  tell(player, `${ELEMENT_COLORS[element]}Drained your ${ELEMENT_NAMES[element]} element into a potion.`);
}

function giveAll(player) {
  for (const id of [ITEMS.fireSword, ITEMS.windMace, ITEMS.waterTrident, ITEMS.lightningBow, ITEMS.earthHelmet, ITEMS.earthChestplate, ITEMS.earthLeggings, ITEMS.earthBoots]) {
    give(player, id);
  }
  for (const element of ELEMENTS) give(player, potionId(element));
}

function isOperator(entity) {
  return entity?.typeId !== "minecraft:player" || entity.commandPermissionLevel >= CommandPermissionLevel.GameDirectors;
}

function findPlayer(name) {
  return world.getPlayers({ name })[0];
}

function run(origin, action, option, arg, targets) {
  const sender = origin.sourceEntity;
  const senderPlayer = sender?.typeId === "minecraft:player" ? sender : undefined;

  if (action === "ability") {
    if (!senderPlayer) return { status: CustomCommandStatus.Failure, message: "Only players can use abilities." };
    const ability = ABILITIES[option];
    if (!ability) return { status: CustomCommandStatus.Failure, message: "Use: /elementals ability weapon1|weapon2|weaponpotion|armor1|armor2|armorpotion" };
    system.run(() => ability(senderPlayer));
    return { status: CustomCommandStatus.Success };
  }

  if (action === "book") {
    if (!senderPlayer) return { status: CustomCommandStatus.Failure, message: "Only players can get a book." };
    if (!BOOKS[option]) return { status: CustomCommandStatus.Failure, message: "Use: /elementals book guide|pvp" };
    system.run(() => giveBook(senderPlayer, BOOKS[option]));
    return { status: CustomCommandStatus.Success };
  }

  if (action === "drain") {
    if (!senderPlayer) return { status: CustomCommandStatus.Failure, message: "Only players can drain their element." };
    system.run(() => drain(senderPlayer));
    return { status: CustomCommandStatus.Success };
  }

  // function: operators only
  if (!isOperator(sender)) return { status: CustomCommandStatus.Failure, message: "You must be an operator to use /elementals function." };
  if (!FUNCTIONS.includes(option)) return { status: CustomCommandStatus.Failure, message: "Use: /elementals function resetcooldown|activatecooldown|changepotion|giveall" };

  let element;
  let nameArg = arg;
  if (option === "changepotion") {
    element = arg;
    nameArg = undefined;
    if (!ELEMENTS.includes(element)) return { status: CustomCommandStatus.Failure, message: "Use: /elementals function changepotion fire|wind|water|lightning|earth [player]" };
  }
  let players = targets?.length ? targets : [];
  if (!players.length && nameArg) {
    const named = findPlayer(nameArg);
    if (!named) return { status: CustomCommandStatus.Failure, message: `No player named ${nameArg}.` };
    players = [named];
  }
  if (!players.length) {
    if (!senderPlayer) return { status: CustomCommandStatus.Failure, message: "Name a player." };
    players = [senderPlayer];
  }

  system.run(() => {
    for (const player of players) {
      const d = data(player);
      if (option === "resetcooldown") d.cooldowns.clear();
      else if (option === "activatecooldown") for (const [key, ticks] of allCooldownKeys()) d.cooldowns.set(key, now() + ticks);
      else if (option === "changepotion") {
        setElement(player, element);
        tell(player, `${ELEMENT_COLORS[element]}Your element is now ${ELEMENT_NAMES[element]}!`);
      } else if (option === "giveall") giveAll(player);
    }
  });
  const names = players.map((p) => p.name).join(", ");
  return { status: CustomCommandStatus.Success, message: `Elementals: ${option} done for ${names}.` };
}

export function registerCommands(startup) {
  const registry = startup.customCommandRegistry;
  registry.registerEnum(`${NS}:action`, ["ability", "drain", "book", "function"]);
  registry.registerEnum(`${NS}:option`, [...Object.keys(ABILITIES), ...FUNCTIONS, ...Object.keys(BOOKS)]);
  registry.registerCommand(
    {
      name: `${NS}:elementals`,
      description: "Elementals abilities and tools",
      permissionLevel: CommandPermissionLevel.Any,
      cheatsRequired: false,
      mandatoryParameters: [{ name: `${NS}:action`, type: CustomCommandParamType.Enum }],
      optionalParameters: [
        { name: `${NS}:option`, type: CustomCommandParamType.Enum },
        { name: "arg", type: CustomCommandParamType.String },
        { name: "player", type: CustomCommandParamType.PlayerSelector },
      ],
    },
    (origin, action, option, arg, targets) => run(origin, action, option, arg === "activate" ? undefined : arg, targets),
  );
}
