package com.kuzey.elementals.network;

import com.kuzey.elementals.Elementals;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Wind Mace state the client needs to draw the player highlights. */
public record AbilityStatePayload(boolean maceHighlight, boolean maceBonus) implements CustomPayload {
	public static final CustomPayload.Id<AbilityStatePayload> ID = new CustomPayload.Id<>(Elementals.id("ability_state"));
	public static final PacketCodec<RegistryByteBuf, AbilityStatePayload> CODEC = PacketCodec.tuple(
		PacketCodecs.BOOLEAN, AbilityStatePayload::maceHighlight,
		PacketCodecs.BOOLEAN, AbilityStatePayload::maceBonus,
		AbilityStatePayload::new
	);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
