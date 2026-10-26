package com.kuzey.eldoria.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.World;

/** A guardian of the Crystal Forest: peaceful until attacked, and glittering with mana. */
public class CrystalGolemEntity extends IronGolemEntity {
	public CrystalGolemEntity(EntityType<? extends IronGolemEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 12;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return IronGolemEntity.createIronGolemAttributes().add(EntityAttributes.MAX_HEALTH, 80.0).add(EntityAttributes.ATTACK_DAMAGE, 12.0);
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		if (this.getEntityWorld().isClient() && this.random.nextInt(4) == 0) {
			this.getEntityWorld().addParticleClient(ParticleTypes.END_ROD, this.getParticleX(0.6), this.getRandomBodyY(), this.getParticleZ(0.6), 0, 0.01, 0);
		}
	}
}
