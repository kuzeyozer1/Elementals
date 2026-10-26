package com.kuzey.eldoria.client;

import com.kuzey.eldoria.item.StaffItem;
import com.kuzey.eldoria.magic.Mana;
import com.kuzey.eldoria.magic.Spell;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * The mana bar, above the hunger bar on the right. It shows while you hold a staff or your mana is not full,
 * with the selected spell's name above it.
 */
public final class ManaHud {
	private static final int WIDTH = 81;

	private ManaHud() {
	}

	static void render(DrawContext context, RenderTickCounter tickCounter) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (client.options.hudHidden || player == null || player.isSpectator() || client.interactionManager == null
			|| !client.interactionManager.hasStatusBars()) {
			return;
		}
		float mana = Mana.get(player);
		ItemStack held = player.getMainHandStack().getItem() instanceof StaffItem ? player.getMainHandStack()
			: player.getOffHandStack().getItem() instanceof StaffItem ? player.getOffHandStack() : ItemStack.EMPTY;
		if (held.isEmpty() && mana >= Mana.MAX) {
			return;
		}
		int x = context.getScaledWindowWidth() / 2 + 10;
		int y = context.getScaledWindowHeight() - 49;
		if (player.getAir() < player.getMaxAir() || player.isSubmergedInWater()) {
			y -= 10;
		}
		int filled = Math.round(mana / Mana.MAX * (WIDTH - 2));
		context.fill(x - 1, y - 1, x + WIDTH + 1, y + 6, 0xFF1A0B2E);
		context.fill(x, y, x + WIDTH, y + 5, 0xFF2B1650);
		context.fill(x + 1, y + 1, x + 1 + filled, y + 4, 0xFF4C6FFF);
		context.fill(x + 1, y + 1, x + 1 + filled, y + 2, 0xFF9DB4FF);
		// Small notches every 10 mana.
		for (int i = 1; i < 10; i++) {
			int nx = x + 1 + i * (WIDTH - 2) / 10;
			context.fill(nx, y + 1, nx + 1, y + 4, 0x55000000);
		}
		String label = (int) mana + "";
		context.drawTextWithShadow(client.textRenderer, Text.literal(label), x + WIDTH + 4, y - 1, 0xFF9DB4FF);
		if (!held.isEmpty()) {
			Spell spell = StaffItem.selected(held);
			boolean enough = player.isCreative() || mana >= spell.manaCost;
			Text name = Text.literal(spell.displayName).formatted(enough ? spell.color : net.minecraft.util.Formatting.DARK_GRAY);
			context.drawTextWithShadow(client.textRenderer, name, x, y - 10, 0xFFFFFFFF);
		}
	}
}
