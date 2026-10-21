package com.kuzey.elementals.client;

import com.kuzey.elementals.Element;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;

/** What the server has told this client about the local player. */
public final class ClientState {
	public static Element element;
	/** Wind Mace highlight: entity id to outline color, worked out by the server. */
	public static Int2IntMap highlightColors = new Int2IntOpenHashMap();

	private ClientState() {
	}

	static void reset() {
		element = null;
		highlightColors = new Int2IntOpenHashMap();
	}
}
