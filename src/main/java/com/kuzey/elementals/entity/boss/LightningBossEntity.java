package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.entity.mob.SparkEntity;
import com.kuzey.elementals.registry.ModEntities;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.world.World;

/** Storm Caller: a giant evoker. Calls lightning on its target, chain lightning, and summons Sparks. */
public class LightningBossEntity extends EvokerEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.LIGHTNING);

	public LightningBossEntity(EntityType<? extends EvokerEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 100;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return EvokerEntity.createEvokerAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 300.0)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 8.0)
			.add(EntityAttributes.GENERIC_ARMOR, 10.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)
			.add(EntityAttributes.GENERIC_SCALE, 2.0);
	}

	@Override
	protected void initGoals() {
		super.initGoals();
		this.goalSelector.clear(goal -> true);
		this.targetSelector.clear(goal -> true);
		this.goalSelector.add(0, new SwimGoal(this));
		this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.6));
		this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16.0F));
		this.goalSelector.add(7, new LookAroundGoal(this));
		this.targetSelector.add(1, new RevengeGoal(this));
		this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		int t = support.tick();
		ServerWorld world = (ServerWorld) this.getWorld();
		LivingEntity target = this.getTarget();
		if (t % 40 == 0 && target != null && this.canSee(target) && this.squaredDistanceTo(target) < 32.0 * 32.0) {
			strike(world, target, 8.0F);
		}
		if (t % 160 == 80) {
			// Chain lightning on everyone nearby.
			for (ServerPlayerEntity player : support.playersNear(16.0)) {
				strike(world, player, 6.0F);
			}
		}
		if (t % 300 == 150 && target != null) {
			for (int i = 0; i < 2; i++) {
				SparkEntity spark = ModEntities.SPARK.create(world);
				if (spark != null) {
					spark.refreshPositionAndAngles(this.getX() + this.random.nextInt(5) - 2, this.getY(), this.getZ() + this.random.nextInt(5) - 2, 0.0F, 0.0F);
					spark.initialize(world, world.getLocalDifficulty(this.getBlockPos()), SpawnReason.MOB_SUMMONED, null);
					spark.setTarget(target);
					world.spawnEntity(spark);
				}
			}
			this.playSound(SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, 2.0F, 1.2F);
		}
	}

	private void strike(ServerWorld world, LivingEntity target, float damage) {
		LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
		if (bolt != null) {
			bolt.refreshPositionAfterTeleport(target.getPos());
			bolt.setCosmetic(true);
			world.spawnEntity(bolt);
		}
		target.damage(world.getDamageSources().create(DamageTypes.LIGHTNING_BOLT, this), damage);
	}

	@Override
	public boolean isTeammate(net.minecraft.entity.Entity other) {
		return other instanceof SparkEntity || super.isTeammate(other);
	}

	@Override
	public BossSupport getBossSupport() {
		return support;
	}

	@Override
	public void setCustomName(Text name) {
		super.setCustomName(name);
		support.setName(this.getDisplayName());
	}

	@Override
	public void onStartedTrackingBy(ServerPlayerEntity player) {
		super.onStartedTrackingBy(player);
		support.onStartedTracking(player);
	}

	@Override
	public void onStoppedTrackingBy(ServerPlayerEntity player) {
		super.onStoppedTrackingBy(player);
		support.onStoppedTracking(player);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		support.write(nbt);
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		support.read(nbt);
	}

	@Override
	public void onDeath(DamageSource damageSource) {
		super.onDeath(damageSource);
		support.onDeath();
	}
}
