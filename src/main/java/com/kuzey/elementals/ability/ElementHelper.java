package com.kuzey.elementals.ability;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.network.ElementSyncPayload;
import com.kuzey.elementals.registry.ModAttachments;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ElementHelper {
	private ElementHelper() {
	}

	public static Element getElement(PlayerEntity player) {
		return player.getAttached(ModAttachments.ELEMENT);
	}

	public static void setElement(ServerPlayerEntity player, Element element) {
		player.setAttached(ModAttachments.ELEMENT, element);
		sync(player);
	}

	public static void sync(ServerPlayerEntity player) {
		Element element = getElement(player);
		ServerPlayNetworking.send(player, new ElementSyncPayload(element == null ? -1 : element.ordinal()));
	}
}
