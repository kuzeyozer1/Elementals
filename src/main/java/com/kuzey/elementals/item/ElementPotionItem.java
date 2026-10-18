package com.kuzey.elementals.item;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.ability.ElementHelper;
import java.util.List;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

/** Drinking it sets your element. It has no other effect. */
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
			Criteria.CONSUME_ITEM.trigger(player, stack);
			player.incrementStat(Stats.USED.getOrCreateStat(this));
			ElementHelper.setElement(player, element);
			player.sendMessage(Text.literal("Your element is now " + element.displayName() + "!").formatted(element.formatting()), true);
		}

		if (user instanceof PlayerEntity player && player.isInCreativeMode()) {
			return stack;
		}

		stack.decrement(1);
		if (stack.isEmpty()) {
			return new ItemStack(Items.GLASS_BOTTLE);
		}
		if (user instanceof PlayerEntity player) {
			player.getInventory().insertStack(new ItemStack(Items.GLASS_BOTTLE));
		}
		return stack;
	}

	@Override
	public int getMaxUseTime(ItemStack stack, LivingEntity user) {
		return 32;
	}

	@Override
	public UseAction getUseAction(ItemStack stack) {
		return UseAction.DRINK;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		return ItemUsage.consumeHeldItem(world, user, hand);
	}

	@Override
	public boolean hasGlint(ItemStack stack) {
		return true;
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.literal("Sets your element to " + element.displayName()).formatted(element.formatting()));
	}
}
