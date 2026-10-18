package com.kuzey.elementals.client;

import com.kuzey.elementals.Element;

/** What the server has told this client about the local player. */
public final class ClientState {
	public static Element element;
	public static boolean maceHighlight;
	public static boolean maceBonus;

	private ClientState() {
	}

	static void reset() {
		element = null;
		maceHighlight = false;
		maceBonus = false;
	}
}
