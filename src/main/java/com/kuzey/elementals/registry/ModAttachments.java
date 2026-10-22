package com.kuzey.elementals.registry;

import com.kuzey.elementals.Element;
import com.mojang.serialization.Codec;
import com.kuzey.elementals.Elementals;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class ModAttachments {
	/** The element a player has from the last element potion they drank. Kept through death. */
	public static final AttachmentType<Element> ELEMENT = AttachmentRegistry.<Element>create(
		Elementals.id("element"),
		builder -> builder.persistent(Element.CODEC).copyOnDeath()
	);

	/** Whether a player has been given the Guide Book on their first join. */
	public static final AttachmentType<Boolean> GOT_GUIDE = AttachmentRegistry.<Boolean>create(
		Elementals.id("got_guide"),
		builder -> builder.persistent(Codec.BOOL).copyOnDeath()
	);

	private ModAttachments() {
	}

	public static void register() {
	}
}
