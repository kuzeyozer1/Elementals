package com.kuzey.elementals.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class ModNetworking {
	private ModNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(ElementSyncPayload.ID, ElementSyncPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(MaceHighlightPayload.ID, MaceHighlightPayload.CODEC);
	}
}
