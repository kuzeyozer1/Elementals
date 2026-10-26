package com.kuzey.eldoria.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.StrayEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.World;

/** An icy archer of the Frostfire Peaks: its arrows slow, and (not being in the burn_in_daylight tag) it never burns in the sun. */
public class FrostWraithEntity extends StrayEntity {
	public FrostWraithEntity(EntityType<? extends StrayEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 8;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return AbstractSkeletonEntity.createAbstractSkeletonAttributes().add(EntityAttributes.MAX_HEALTH, 26.0).add(EntityAttributes.MOVEMENT_SPEED, 0.28);
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		if (this.getEntityWorld().isClient() && this.random.nextInt(3) == 0) {
			this.getEntityWorld().addParticleClient(ParticleTypes.SNOWFLAKE, this.getParticleX(0.5), this.getRandomBodyY(), this.getParticleZ(0.5), 0, -0.02, 0);
		}
	}
}
