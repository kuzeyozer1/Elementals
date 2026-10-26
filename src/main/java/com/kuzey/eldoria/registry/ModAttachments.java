package com.kuzey.eldoria.registry;

import com.kuzey.eldoria.Eldoria;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.PacketCodecs;

public final class ModAttachments {
	/** A player's mana, saved with the player and sent to their own client for the mana bar. */
	public static final AttachmentType<Float> MANA = AttachmentRegistry.<Float>builder()
		.persistent(Codec.FLOAT)
		.copyOnDeath()
		.initializer(() -> 100.0F)
		.syncWith(PacketCodecs.FLOAT, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Eldoria.id("mana"));

	private ModAttachments() {
	}

	public static void register() {
	}
}
