package com.kuzey.elementals.network;

import com.kuzey.elementals.Elementals;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Tells the client which element the player has; -1 means none. */
public record ElementSyncPayload(int element) implements CustomPayload {
	public static final CustomPayload.Id<ElementSyncPayload> ID = new CustomPayload.Id<>(Elementals.id("element_sync"));
	public static final PacketCodec<RegistryByteBuf, ElementSyncPayload> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, ElementSyncPayload::element,
		ElementSyncPayload::new
	);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
