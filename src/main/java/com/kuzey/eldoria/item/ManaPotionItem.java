package com.kuzey.eldoria.item;

import com.kuzey.eldoria.magic.Mana;
import java.util.function.Consumer;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/** Restores mana when drunk. */
public class ManaPotionItem extends Item {
	private final float mana;

	public ManaPotionItem(float mana, Settings settings) {
		super(settings);
		this.mana = mana;
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
		if (!world.isClient() && user instanceof PlayerEntity player) {
			Mana.add(player, mana);
		}
		return super.finishUsing(stack, world, user);
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
		tooltip.accept(Text.literal("Restores " + (int) mana + " mana").formatted(Formatting.BLUE));
	}
}
