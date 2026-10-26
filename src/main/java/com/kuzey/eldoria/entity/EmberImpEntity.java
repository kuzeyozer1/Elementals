package com.kuzey.eldoria.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.world.World;

/** A flickering fire spirit of the Ashen Wastes that throws fireballs, like a blaze. */
public class EmberImpEntity extends BlazeEntity {
	public EmberImpEntity(EntityType<? extends BlazeEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 10;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return BlazeEntity.createBlazeAttributes().add(EntityAttributes.MAX_HEALTH, 24.0).add(EntityAttributes.SCALE, 0.7);
	}
}
