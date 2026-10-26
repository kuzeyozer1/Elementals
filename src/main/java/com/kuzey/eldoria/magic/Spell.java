package com.kuzey.eldoria.magic;

import net.minecraft.util.Formatting;

/** Every spell a staff can cast, with its mana cost and cooldown. */
public enum Spell {
	ARCANE_BOLT("Arcane Bolt", Formatting.LIGHT_PURPLE, 6, 8, "A fast bolt of arcane energy: 6 damage."),
	FIREBALL("Fireball", Formatting.GOLD, 15, 30, "Explodes in flames: 8 damage around it."),
	FROST_NOVA("Frost Nova", Formatting.AQUA, 20, 60, "Freezes and slows everything within 6 blocks."),
	BLINK("Blink", Formatting.DARK_PURPLE, 25, 40, "Teleports you up to 18 blocks where you look."),
	HEAL("Mending Light", Formatting.GREEN, 30, 200, "Heals 8 health and gives Regeneration."),
	CHAIN_LIGHTNING("Chain Lightning", Formatting.YELLOW, 35, 80, "Arcs between up to 5 enemies: 7 damage each."),
	LEVITATE("Featherwind", Formatting.WHITE, 15, 60, "Lifts you into the air and lets you float down."),
	SPIRIT_WOLVES("Spirit Wolves", Formatting.BLUE, 50, 600, "Summons 3 spirit wolves for 40 seconds.");

	public final String displayName;
	public final Formatting color;
	public final float manaCost;
	public final int cooldownTicks;
	public final String description;

	Spell(String displayName, Formatting color, float manaCost, int cooldownTicks, String description) {
		this.displayName = displayName;
		this.color = color;
		this.manaCost = manaCost;
		this.cooldownTicks = cooldownTicks;
		this.description = description;
	}

	public static Spell byIndex(int index) {
		Spell[] spells = values();
		return spells[Math.floorMod(index, spells.length)];
	}
}
