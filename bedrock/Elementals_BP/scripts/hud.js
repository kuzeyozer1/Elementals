import { system, world } from "@minecraft/server";
import { SLOT_GLYPHS } from "./constants.js";
import { data, getElement, now } from "./state.js";

/**
 * The element slot above the hotbar: an icon glyph from the resource pack font, kept on the action bar.
 * Ability messages are shown next to it for a few seconds.
 */
export function registerHud() {
  system.runInterval(() => {
    const t = now();
    for (const player of world.getAllPlayers()) {
      const d = data(player);
      const glyph = SLOT_GLYPHS[getElement(player) ?? "none"];
      const text = t < d.messageUntil ? `${glyph}\n${d.message}` : glyph;
      player.onScreenDisplay.setActionBar(text);
    }
  }, 5);
}
