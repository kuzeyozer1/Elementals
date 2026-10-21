package com.kuzey.elementals.ability;

import java.util.HashMap;
import java.util.Map;

/** Per-player ability state. Lives on the server only and resets when the player leaves. */
public class PlayerAbilityData {
	/** Cooldown key to the server tick at which it ends. */
	final Map<String, Long> cooldownEnds = new HashMap<>();

	// Fire Sword
	boolean fireDamageActive;
	int fireDamageStacks;
	boolean fireArmorActive;
	int fireArmorStacks;

	// Wind Mace
	/** Server tick at which the Wind Mace highlight ends. */
	long maceHighlightUntil;
	boolean maceHighlightShown;
	boolean maceBonus;
	boolean noFall;
	boolean leftGround;
	long launchTick;

	// Water Trident
	int tridentStrikes;
	long tridentPowerUntil;

	// Lightning Bow
	long bowDamageUntil;
	long bowLightningUntil;
	long bowArmorUntil;

	// Earth Armor
	long earthHealUntil;
	long earthBoostUntil;
	boolean earthBoostActive;

	long cooldownLeft(String key, long now) {
		return Math.max(0, cooldownEnds.getOrDefault(key, 0L) - now);
	}

	void startCooldown(String key, long now, int ticks) {
		cooldownEnds.put(key, now + ticks);
	}
}
