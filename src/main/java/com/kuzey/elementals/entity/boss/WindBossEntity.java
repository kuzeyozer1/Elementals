package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ProjectileDeflection;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.BreezeEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Tempest: a giant breeze. Gales, a vortex and a tornado that throws players into the walls; deflects projectiles and calls breezes when enraged. */
public class WindBossEntity extends BreezeEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.WIND);

	public WindBossEntity(EntityType<? extends BreezeEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 150;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return BreezeEntity.createBreezeAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, BossSupport.MAX_HEALTH)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 12.0)
			.add(EntityAttributes.GENERIC_ARMOR, 10.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
			.add(EntityAttributes.GENERIC_SCALE, 2.5);
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		ServerWorld world = (ServerWorld) this.getWorld();
		if (support.tick()) {
			support.summon(EntityType.BREEZE, 2);
			this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, -1, 1));
		}
		if (support.due(120, 0)) {
			// Gale: throw nearby players up and away.
			world.spawnParticles(ParticleTypes.GUST_EMITTER_SMALL, this.getX(), this.getY() + 1.0, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			this.playSound(SoundEvents.ENTITY_BREEZE_WIND_BURST.value(), 3.0F, 0.6F);
			for (ServerPlayerEntity player : support.playersNear(10.0)) {
				Vec3d away = player.getPos().subtract(this.getPos()).multiply(1.0, 0.0, 1.0).normalize().multiply(1.8);
				player.setVelocity(away.x, 1.3, away.z);
				player.velocityModified = true;
				player.damage(this.getDamageSources().mobAttack(this), 6.0F);
			}
		}
		if (support.due(200, 100)) {
			// Vortex: pull players in.
			this.playSound(SoundEvents.ENTITY_BREEZE_INHALE, 3.0F, 0.5F);
			for (ServerPlayerEntity player : support.playersNear(18.0)) {
				Vec3d pull = this.getPos().subtract(player.getPos()).normalize().multiply(1.3);
				player.setVelocity(pull.x, 0.4, pull.z);
				player.velocityModified = true;
				world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 15, 0.3, 0.5, 0.3, 0.05);
			}
		}
		if (support.due(160, 50)) {
			// Tornado: spin players around the boss and fling them into the walls.
			this.playSound(SoundEvents.ENTITY_BREEZE_CHARGE, 3.0F, 0.5F);
			for (int i = 0; i < 12; i++) {
				world.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + i * 0.6, this.getZ(), 8, 0.3 + i * 0.15, 0.1, 0.3 + i * 0.15, 0.05);
			}
			for (ServerPlayerEntity player : support.playersNear(16.0)) {
				Vec3d offset = player.getPos().subtract(this.getPos()).multiply(1.0, 0.0, 1.0).normalize();
				Vec3d spin = new Vec3d(-offset.z, 0.0, offset.x).multiply(2.2).add(offset.multiply(0.8));
				player.setVelocity(spin.x, 0.9, spin.z);
				player.velocityModified = true;
				player.damage(this.getDamageSources().mobAttack(this), 4.0F);
			}
		}
	}

	@Override
	public ProjectileDeflection getProjectileDeflection(ProjectileEntity projectile) {
		// Like a normal breeze, the wind turns aside everything except wind charges.
		if (projectile.getType() == EntityType.WIND_CHARGE || projectile.getType() == EntityType.BREEZE_WIND_CHARGE) {
			return ProjectileDeflection.NONE;
		}
		return ProjectileDeflection.SIMPLE;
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
