package com.kuzey.elementals.client;

import net.minecraft.entity.Entity;

/**
 * Wind Mace ability 2: outlines other players, visible only to you, by what a mace hit from your current fall would do.
 * The server works out the colors (see MaceHighlightColors): red = one-hit kill, black = breaks all their armor,
 * brown = both, green = only damages.
 */
public final class MaceHighlight {
	private MaceHighlight() {
	}

	/** The outline color for an entity, or null if it should not be highlighted. */
	public static Integer colorFor(Entity entity) {
		int id = entity.getId();
		return ClientState.highlightColors.containsKey(id) ? ClientState.highlightColors.get(id) : null;
	}
}
