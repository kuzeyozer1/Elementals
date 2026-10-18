package com.kuzey.elementals;

import com.mojang.serialization.Codec;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.util.Formatting;
import net.minecraft.util.StringIdentifiable;

public enum Element implements StringIdentifiable {
	FIRE("fire", Formatting.RED, BossBar.Color.RED),
	WIND("wind", Formatting.WHITE, BossBar.Color.WHITE),
	WATER("water", Formatting.BLUE, BossBar.Color.BLUE),
	LIGHTNING("lightning", Formatting.YELLOW, BossBar.Color.YELLOW),
	EARTH("earth", Formatting.GREEN, BossBar.Color.GREEN);

	public static final Codec<Element> CODEC = StringIdentifiable.createCodec(Element::values);

	private final String id;
	private final Formatting formatting;
	private final BossBar.Color barColor;

	Element(String id, Formatting formatting, BossBar.Color barColor) {
		this.id = id;
		this.formatting = formatting;
		this.barColor = barColor;
	}

	public String id() {
		return id;
	}

	public Formatting formatting() {
		return formatting;
	}

	public BossBar.Color barColor() {
		return barColor;
	}

	public String displayName() {
		return Character.toUpperCase(id.charAt(0)) + id.substring(1);
	}

	@Override
	public String asString() {
		return id;
	}

	public static Element byOrdinal(int ordinal) {
		return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : null;
	}
}
