package com.kuzey.elementals.item;

import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class FireSwordItem extends SwordItem {
	public FireSwordItem(ToolMaterial material, Settings settings) {
		super(material, settings);
	}

	@Override
	public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		// Built-in Fire Aspect II: 4 seconds per level.
		target.setOnFireFor(8.0F);
		return super.postHit(stack, target, attacker);
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.literal("Passive: Fire Aspect II").formatted(Formatting.GOLD));
		tooltip.add(Text.literal("/elementals ability weapon1: +2 damage per hit (max +20)").formatted(Formatting.GRAY));
		tooltip.add(Text.literal("/elementals ability weapon2: +2 armor damage per hit (max +20)").formatted(Formatting.GRAY));
		tooltip.add(Text.literal("/elementals ability weaponpotion: both + Strength III").formatted(Formatting.RED));
	}
}
