package com.kuzey.elementals.registry;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class ModAttachments {
	/** The element a player has from the last element potion they drank. Kept through death. */
	public static final AttachmentType<Element> ELEMENT = AttachmentRegistry.<Element>create(
		Elementals.id("element"),
		builder -> builder.persistent(Element.CODEC).copyOnDeath()
	);

	private ModAttachments() {
	}

	public static void register() {
	}
}
