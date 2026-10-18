package com.kuzey.elementals.entity.mob;

import java.util.EnumSet;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.GoToWalkTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** A hostile floating spirit of the Aether that zaps players from a distance. */
public class StormWispEntity extends BlazeEntity {
	public StormWispEntity(EntityType<? extends BlazeEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 8;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return BlazeEntity.createBlazeAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 16.0)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(4, new ZapGoal(this));
		this.goalSelector.add(5, new GoToWalkTargetGoal(this, 1.0));
		this.goalSelector.add(7, new WanderAroundFarGoal(this, 1.0, 0.0F));
		this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
		this.goalSelector.add(8, new LookAroundGoal(this));
		this.targetSelector.add(1, new RevengeGoal(this));
		this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
	}

	@Override
	public boolean hurtByWater() {
		return false;
	}

	static class ZapGoal extends Goal {
		private final StormWispEntity wisp;
		private int cooldown;

		ZapGoal(StormWispEntity wisp) {
			this.wisp = wisp;
			this.setControls(EnumSet.of(Goal.Control.LOOK));
		}

		@Override
		public boolean canStart() {
			LivingEntity target = wisp.getTarget();
			return target != null && target.isAlive() && wisp.canTarget(target);
		}

		@Override
		public boolean shouldRunEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			LivingEntity target = wisp.getTarget();
			if (target == null) {
				return;
			}
			wisp.getLookControl().lookAt(target, 10.0F, 10.0F);
			if (--cooldown > 0) {
				return;
			}
			if (wisp.squaredDistanceTo(target) < 16.0 * 16.0 && wisp.canSee(target)) {
				cooldown = 40;
				if (wisp.getWorld() instanceof ServerWorld world) {
					Vec3d from = wisp.getEyePos();
					Vec3d to = target.getEyePos();
					for (int i = 0; i <= 10; i++) {
						Vec3d p = from.lerp(to, i / 10.0);
						world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
					}
					target.damage(wisp.getDamageSources().mobAttack(wisp), (float) wisp.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE));
					wisp.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 0.5F, 2.0F);
				}
			} else {
				wisp.getMoveControl().moveTo(target.getX(), target.getY() + 2.0, target.getZ(), 1.0);
			}
		}
	}
}
