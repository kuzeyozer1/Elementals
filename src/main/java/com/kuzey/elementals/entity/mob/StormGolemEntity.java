package com.kuzey.elementals.entity.mob;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

/** A slow, tanky hostile golem of the Lightning Dimension. */
public class StormGolemEntity extends IronGolemEntity {
	public StormGolemEntity(EntityType<? extends IronGolemEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 15;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return IronGolemEntity.createIronGolemAttributes()
			.add(EntityAttributes.MAX_HEALTH, 60.0)
			.add(EntityAttributes.MOVEMENT_SPEED, 0.18)
			.add(EntityAttributes.ATTACK_DAMAGE, 10.0)
			.add(EntityAttributes.ARMOR, 10.0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(1, new MeleeAttackGoal(this, 1.0, true));
		this.goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
		this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
		this.goalSelector.add(9, new LookAroundGoal(this));
		this.targetSelector.add(1, new RevengeGoal(this));
		this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
	}

	@Override
	public boolean canImmediatelyDespawn(double distanceSquared) {
		return true;
	}
}
