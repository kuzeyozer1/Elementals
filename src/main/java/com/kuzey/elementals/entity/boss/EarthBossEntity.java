package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.RavagerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Behemoth: a giant ravager. Earthquakes, stone skin, charges and stone spikes from the floor; calls silverfish when enraged. */
public class EarthBossEntity extends RavagerEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.EARTH);

	public EarthBossEntity(EntityType<? extends RavagerEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 150;
	}

	private int chargeTicks;
	private boolean chargeHit;

	public static DefaultAttributeContainer.Builder createAttributes() {
		return RavagerEntity.createRavagerAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, BossSupport.MAX_HEALTH)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 20.0)
			.add(EntityAttributes.GENERIC_ARMOR, 18.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
			.add(EntityAttributes.GENERIC_SCALE, 1.5);
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		ServerWorld world = (ServerWorld) this.getWorld();
		if (support.tick()) {
			support.summon(EntityType.SILVERFISH, 4);
			this.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, -1, 0));
			this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, -1, 0));
		}
		if (support.due(120, 0) && this.isOnGround()) {
			// Earthquake: hurts and slows players standing on the ground nearby.
			this.playSound(SoundEvents.ENTITY_RAVAGER_ROAR, 3.0F, 0.6F);
			world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.DIRT.getDefaultState()),
				this.getX(), this.getY() + 0.2, this.getZ(), 300, 6.0, 0.2, 6.0, 0.2);
			for (ServerPlayerEntity player : support.playersNear(10.0)) {
				if (player.isOnGround()) {
					player.damage(this.getDamageSources().mobAttack(this), 8.0F);
					player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
					player.setVelocity(player.getVelocity().x, 0.6, player.getVelocity().z);
					player.velocityModified = true;
				}
			}
		}
		if (support.due(200, 100)) {
			// Stone Skin
			this.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 1));
			this.playSound(SoundEvents.BLOCK_STONE_PLACE, 3.0F, 0.5F);
		}
		LivingEntity target = this.getTarget();
		if (support.due(100, 50) && target != null && this.squaredDistanceTo(target) > 16.0) {
			// Charge at the target.
			Vec3d dir = target.getPos().subtract(this.getPos()).multiply(1.0, 0.0, 1.0).normalize().multiply(1.6);
			this.setVelocity(dir.x, 0.3, dir.z);
			this.velocityModified = true;
			chargeTicks = 15;
			chargeHit = false;
			this.playSound(SoundEvents.ENTITY_RAVAGER_STEP, 3.0F, 0.5F);
		}
		if (chargeTicks > 0) {
			chargeTicks--;
			if (!chargeHit) {
				for (ServerPlayerEntity player : support.playersNear(2.5 * this.getScale())) {
					chargeHit = true;
					player.damage(this.getDamageSources().mobAttack(this), 14.0F);
					Vec3d push = player.getPos().subtract(this.getPos()).normalize().multiply(2.0);
					player.setVelocity(push.x, 0.6, push.z);
					player.velocityModified = true;
				}
			}
		}
		if (support.due(160, 80)) {
			// Stone Spikes: cracks appear under every player, then spikes burst out a second later.
			for (ServerPlayerEntity player : support.playersNear(16.0)) {
				Vec3d spot = player.getPos();
				world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.STONE.getDefaultState()),
					spot.x, spot.y + 0.1, spot.z, 40, 0.6, 0.0, 0.6, 0.0);
				support.schedule(20, () -> {
					world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.STONE.getDefaultState()),
						spot.x, spot.y + 0.5, spot.z, 80, 0.3, 1.0, 0.3, 0.2);
					world.playSound(null, spot.x, spot.y, spot.z, SoundEvents.BLOCK_POINTED_DRIPSTONE_LAND, this.getSoundCategory(), 2.0F, 0.6F);
					for (ServerPlayerEntity hit : support.playersNear(40.0)) {
						if (hit.squaredDistanceTo(spot) <= 1.5 * 1.5) {
							hit.damage(this.getDamageSources().mobAttack(this), 10.0F);
							hit.setVelocity(hit.getVelocity().x, 1.0, hit.getVelocity().z);
							hit.velocityModified = true;
						}
					}
				});
			}
		}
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
