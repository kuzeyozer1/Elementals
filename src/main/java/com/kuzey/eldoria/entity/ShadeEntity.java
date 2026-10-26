package com.kuzey.eldoria.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

/** A tall shadow of the Whispering Woods: like an enderman, but its touch brings darkness. */
public class ShadeEntity extends EndermanEntity {
	public ShadeEntity(EntityType<? extends EndermanEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 8;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return EndermanEntity.createEndermanAttributes().add(EntityAttributes.MAX_HEALTH, 36.0).add(EntityAttributes.ATTACK_DAMAGE, 6.0);
	}

	@Override
	public boolean tryAttack(ServerWorld world, Entity target) {
		boolean hit = super.tryAttack(world, target);
		if (hit && target instanceof LivingEntity living) {
			living.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 100, 0), this);
		}
		return hit;
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		if (this.getEntityWorld().isClient()) {
			this.getEntityWorld().addParticleClient(ParticleTypes.SMOKE, this.getParticleX(0.5), this.getRandomBodyY(), this.getParticleZ(0.5), 0, 0.02, 0);
		}
	}
}
