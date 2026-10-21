package com.kuzey.elementals.network;

import com.kuzey.elementals.Elementals;
import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** The Wind Mace highlight: which players to outline for the client, and in which color. Empty when it ends. */
public record MaceHighlightPayload(List<Integer> entityIds, List<Integer> colors) implements CustomPayload {
	public static final CustomPayload.Id<MaceHighlightPayload> ID = new CustomPayload.Id<>(Elementals.id("mace_highlight"));
	public static final PacketCodec<RegistryByteBuf, MaceHighlightPayload> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT.collect(PacketCodecs.toList()), MaceHighlightPayload::entityIds,
		PacketCodecs.INTEGER.collect(PacketCodecs.toList()), MaceHighlightPayload::colors,
		MaceHighlightPayload::new
	);

	public static final MaceHighlightPayload NONE = new MaceHighlightPayload(List.of(), List.of());

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
