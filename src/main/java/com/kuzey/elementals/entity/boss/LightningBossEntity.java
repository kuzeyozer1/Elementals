package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.entity.mob.SparkEntity;
import com.kuzey.elementals.entity.mob.StormGolemEntity;
import com.kuzey.elementals.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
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
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Storm Caller: a giant evoker. Targeted lightning, chain lightning, lightning barrages and rings to dodge; summons Sparks and a Storm Golem when enraged. */
public class LightningBossEntity extends EvokerEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.LIGHTNING);

	public LightningBossEntity(EntityType<? extends EvokerEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 150;
	}

	private static final double RING_INNER = 3.0;
	private static final double RING_OUTER = 7.0;

	public static DefaultAttributeContainer.Builder createAttributes() {
		return EvokerEntity.createEvokerAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, BossSupport.MAX_HEALTH)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 12.0)
			.add(EntityAttributes.GENERIC_ARMOR, 12.0)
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
		ServerWorld world = (ServerWorld) this.getWorld();
		if (support.tick()) {
			support.summon(ModEntities.SPARK, 3);
			support.summon(ModEntities.STORM_GOLEM, 1);
			this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, -1, 1));
		}
		LivingEntity target = this.getTarget();
		if (support.due(40, 0) && target != null && this.canSee(target) && this.squaredDistanceTo(target) < 32.0 * 32.0) {
			strike(world, target, 10.0F);
		}
		if (support.due(160, 80)) {
			// Chain lightning on everyone nearby.
			for (ServerPlayerEntity player : support.playersNear(16.0)) {
				strike(world, player, 8.0F);
			}
		}
		if (support.due(120, 60) && target != null) {
			// Barrage: three bolts land where the target was standing; keep moving to dodge them.
			for (int i = 1; i <= 3; i++) {
				support.schedule(i * 10, () -> {
					LivingEntity current = this.getTarget();
					if (current != null) {
						Vec3d spot = current.getPos();
						world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, spot.x, spot.y + 0.1, spot.z, 30, 0.6, 0.0, 0.6, 0.0);
						support.schedule(10, () -> strikeAt(world, spot, 10.0F, 1.5));
					}
				});
			}
		}
		if (support.due(200, 100)) {
			// Lightning Ring: telegraphed for 1.5 seconds; stand close to the boss or far away.
			Vec3d center = this.getPos();
			for (int i = 0; i < 6; i++) {
				support.schedule(i * 5, () -> ringParticles(world, center));
			}
			support.schedule(30, () -> {
				for (ServerPlayerEntity player : support.playersNear(RING_OUTER + 1.0)) {
					double distance = Math.sqrt(player.squaredDistanceTo(center.x, player.getY(), center.z));
					if (distance >= RING_INNER && distance <= RING_OUTER) {
						strike(world, player, 12.0F);
					}
				}
				this.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 3.0F, 1.0F);
			});
		}
		if (support.due(300, 150) && target != null) {
			support.summon(ModEntities.SPARK, 2);
			this.playSound(SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, 2.0F, 1.2F);
		}
	}

	private static void ringParticles(ServerWorld world, Vec3d center) {
		for (int i = 0; i < 48; i++) {
			double angle = i * Math.PI * 2.0 / 48.0;
			for (double r = RING_INNER; r <= RING_OUTER; r += 2.0) {
				world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x + Math.cos(angle) * r, center.y + 0.2, center.z + Math.sin(angle) * r, 1, 0.0, 0.0, 0.0, 0.0);
			}
		}
	}

	private void strike(ServerWorld world, LivingEntity target, float damage) {
		spawnBolt(world, target.getPos());
		target.damage(world.getDamageSources().create(DamageTypes.LIGHTNING_BOLT, this), damage);
	}

	private void strikeAt(ServerWorld world, Vec3d spot, float damage, double radius) {
		spawnBolt(world, spot);
		for (ServerPlayerEntity player : support.playersNear(40.0)) {
			if (player.squaredDistanceTo(spot) <= radius * radius) {
				player.damage(world.getDamageSources().create(DamageTypes.LIGHTNING_BOLT, this), damage);
			}
		}
	}

	private static void spawnBolt(ServerWorld world, Vec3d pos) {
		LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
		if (bolt != null) {
			bolt.refreshPositionAfterTeleport(pos);
			bolt.setCosmetic(true);
			world.spawnEntity(bolt);
		}
	}

	@Override
	public boolean isTeammate(Entity other) {
		return other instanceof SparkEntity || other instanceof StormGolemEntity || super.isTeammate(other);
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
