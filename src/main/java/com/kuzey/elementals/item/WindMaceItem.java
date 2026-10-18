package com.kuzey.elementals.item;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class WindMaceItem extends MaceItem {
	/** Density V adds 0.5 damage per level for every block fallen. */
	public static final float DENSITY_PER_BLOCK = 2.5F;

	public WindMaceItem(Settings settings) {
		super(settings);
	}

	@Override
	public float getBonusAttackDamage(Entity target, float baseAttackDamage, DamageSource damageSource) {
		float bonus = super.getBonusAttackDamage(target, baseAttackDamage, damageSource);
		if (bonus > 0.0F && damageSource.getSource() instanceof LivingEntity attacker) {
			bonus += DENSITY_PER_BLOCK * attacker.fallDistance;
		}
		return bonus;
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.literal("Passive: hits like a Density V mace").formatted(Formatting.AQUA));
		tooltip.add(Text.literal("/ability weapon1: launch 25 blocks, no fall damage").formatted(Formatting.GRAY));
		tooltip.add(Text.literal("/ability weapon2: highlight players by hit outcome").formatted(Formatting.GRAY));
		tooltip.add(Text.literal("/ability weaponpotion: launch 30, highlight, +3 damage").formatted(Formatting.WHITE));
	}
}
