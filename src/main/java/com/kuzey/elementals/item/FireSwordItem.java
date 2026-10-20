package com.kuzey.elementals.item;

import java.util.function.Consumer;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** A netherite-grade sword (its stats come from the item settings) with built-in Fire Aspect II. */
public class FireSwordItem extends Item {
	public FireSwordItem(Settings settings) {
		super(settings);
	}

	@Override
	public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		// Built-in Fire Aspect II: 4 seconds per level.
		target.setOnFireFor(8.0F);
		super.postHit(stack, target, attacker);
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
		tooltip.accept(Text.literal("Passive: Fire Aspect II").formatted(Formatting.GOLD));
		tooltip.accept(Text.literal("/elementals ability weapon1: +2 damage per hit (max +20)").formatted(Formatting.GRAY));
		tooltip.accept(Text.literal("/elementals ability weapon2: +2 armor damage per hit (max +20)").formatted(Formatting.GRAY));
		tooltip.accept(Text.literal("/elementals ability weaponpotion: both + Strength III").formatted(Formatting.RED));
	}
}
