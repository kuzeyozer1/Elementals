package com.kuzey.elementals.client;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;

/** The element slot shown above the hotbar. It is empty until you drink an element potion. */
public final class ElementHud {
	private static final Identifier SLOT = Elementals.id("textures/gui/element_slot.png");
	private static final int SLOT_SIZE = 22;
	/** Distance from the bottom of the screen; sits above the hearts, hunger bar and action bar text. */
	private static final int OFFSET_FROM_BOTTOM = 92;

	private ElementHud() {
	}

	static void render(DrawContext context, RenderTickCounter tickCounter) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.options.hudHidden || client.player == null || client.player.isSpectator()) {
			return;
		}
		int x = context.getScaledWindowWidth() / 2 - SLOT_SIZE / 2;
		int y = context.getScaledWindowHeight() - OFFSET_FROM_BOTTOM;

		RenderSystem.enableBlend();
		context.drawTexture(SLOT, x, y, 0, 0, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE);
		Element element = ClientState.element;
		if (element != null) {
			Identifier icon = Elementals.id("textures/gui/element/" + element.id() + ".png");
			context.drawTexture(icon, x + 3, y + 3, 0, 0, 16, 16, 16, 16);
		}
		RenderSystem.disableBlend();
	}
}
