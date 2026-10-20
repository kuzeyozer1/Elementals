package com.kuzey.elementals.item;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** A normal trident with built-in Loyalty III (see TridentEntityMixin). */
public class WaterTridentItem extends TridentItem {
	public static final int LOYALTY = 3;

	public WaterTridentItem(Item.Settings settings) {
		super(settings);
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
		tooltip.accept(Text.literal("Passive: Loyalty III").formatted(Formatting.BLUE));
		tooltip.accept(Text.literal("/elementals ability weapon1: next 3 thrown hits strike lightning").formatted(Formatting.GRAY));
		tooltip.accept(Text.literal("/elementals ability weapon2: 15 damage for 5 seconds").formatted(Formatting.GRAY));
		tooltip.accept(Text.literal("/elementals ability weaponpotion: both + lightning storm (20 blocks)").formatted(Formatting.BLUE));
	}
}
