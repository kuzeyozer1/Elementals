package com.kuzey.elementals.entity.mob;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.ParrotEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** A passive bird of the Aether. Unlike parrots it cannot be tamed. */
public class SkyGliderEntity extends ParrotEntity {
	public SkyGliderEntity(EntityType<? extends ParrotEntity> type, World world) {
		super(type, world);
	}

	@Override
	public ActionResult interactMob(PlayerEntity player, Hand hand) {
		if (player.getStackInHand(hand).isIn(ItemTags.PARROT_FOOD) || player.getStackInHand(hand).isIn(ItemTags.PARROT_POISONOUS_FOOD)) {
			return ActionResult.PASS;
		}
		return super.interactMob(player, hand);
	}
}
