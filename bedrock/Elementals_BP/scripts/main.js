import { system, world } from "@minecraft/server";
import { registerAbilities } from "./abilities.js";
import { registerAether } from "./aether.js";
import { registerBosses } from "./bosses.js";
import { registerBooks } from "./books.js";
import { registerCommands } from "./commands.js";
import { registerHud } from "./hud.js";
import { registerPortals } from "./portals.js";
import { forget } from "./state.js";
import { registerStorm } from "./storm.js";
import { registerTemples } from "./temples.js";

system.beforeEvents.startup.subscribe((startup) => {
  registerCommands(startup);
});

registerAbilities();
registerHud();
registerTemples();
registerAether();
registerPortals();
registerBosses();
registerBooks();
registerStorm();

world.afterEvents.playerLeave.subscribe(({ playerId }) => forget(playerId));
