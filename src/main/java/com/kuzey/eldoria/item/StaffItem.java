package com.kuzey.eldoria.item;

import com.kuzey.eldoria.magic.Spell;
import com.kuzey.eldoria.magic.SpellCaster;
import java.util.function.Consumer;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * A staff casts its selected spell on use; sneak and use to switch spells. The selected spell is stored on the stack,
 * so the client can show it in the mana bar.
 */
public class StaffItem extends Item {
	private static final String SPELL_KEY = "eldoria_spell";
	private final int spellCount;

	public StaffItem(int spellCount, Settings settings) {
		super(settings);
		this.spellCount = spellCount;
	}

	public int spellCount() {
		return spellCount;
	}

	public static Spell selected(ItemStack stack) {
		int count = stack.getItem() instanceof StaffItem staff ? staff.spellCount : Spell.values().length;
		NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
		int index = data == null ? 0 : data.copyNbt().getInt(SPELL_KEY, 0);
		return Spell.byIndex(Math.floorMod(index, count));
	}

	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (!(user instanceof ServerPlayerEntity player)) {
			return ActionResult.SUCCESS;
		}
		if (player.isSneaking()) {
			int next = (selected(stack).ordinal() + 1) % spellCount;
			NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putInt(SPELL_KEY, next));
			Spell spell = Spell.byIndex(next);
			player.sendMessage(Text.literal("Spell: ").formatted(Formatting.GRAY).append(Text.literal(spell.displayName).formatted(spell.color))
				.append(Text.literal("  (" + (int) spell.manaCost + " mana)").formatted(Formatting.BLUE)), true);
			world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0F, 1.0F + next * 0.08F);
			return ActionResult.SUCCESS;
		}
		if (SpellCaster.tryCast(player, selected(stack))) {
			player.swingHand(hand, true);
			return ActionResult.SUCCESS_SERVER;
		}
		return ActionResult.FAIL;
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
		Spell current = selected(stack);
		tooltip.accept(Text.literal("Use to cast, sneak + use to switch").formatted(Formatting.DARK_GRAY));
		for (int i = 0; i < spellCount; i++) {
			Spell spell = Spell.byIndex(i);
			Text line = Text.literal((spell == current ? "> " : "  ") + spell.displayName).formatted(spell == current ? spell.color : Formatting.GRAY)
				.append(Text.literal(" " + (int) spell.manaCost).formatted(Formatting.BLUE));
			tooltip.accept(line);
		}
		tooltip.accept(Text.literal(current.description).formatted(Formatting.ITALIC, Formatting.DARK_AQUA));
	}
}
