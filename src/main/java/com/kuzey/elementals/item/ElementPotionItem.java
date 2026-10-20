package com.kuzey.elementals.item;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.ability.ElementHelper;
import java.util.function.Consumer;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.world.World;

/** Drinking it sets your element. It has no other effect. Drinking and the empty bottle come from its components. */
public class ElementPotionItem extends Item {
	private final Element element;

	public ElementPotionItem(Element element, Settings settings) {
		super(settings);
		this.element = element;
	}

	public Element getElement() {
		return element;
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
		if (user instanceof ServerPlayerEntity player) {
			ElementHelper.setElement(player, element);
			player.sendMessage(Text.literal("Your element is now " + element.displayName() + "!").formatted(element.formatting()), true);
		}
		return super.finishUsing(stack, world, user);
	}

	@Override
	public boolean hasGlint(ItemStack stack) {
		return true;
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
		tooltip.accept(Text.literal("Sets your element to " + element.displayName()).formatted(element.formatting()));
	}
}
