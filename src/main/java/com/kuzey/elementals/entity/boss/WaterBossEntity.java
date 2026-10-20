package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Leviathan: a giant elder guardian. Whirlpools, an undertow that drags players down and blinds them, and guardian reinforcements. */
public class WaterBossEntity extends ElderGuardianEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.WATER);

	public WaterBossEntity(EntityType<? extends ElderGuardianEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 150;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return ElderGuardianEntity.createElderGuardianAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, BossSupport.MAX_HEALTH)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 12.0)
			.add(EntityAttributes.GENERIC_ARMOR, 10.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
			.add(EntityAttributes.GENERIC_SCALE, 1.5);
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		ServerWorld world = (ServerWorld) this.getWorld();
		if (support.tick()) {
			support.summon(EntityType.GUARDIAN, 3);
			this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, -1, 1));
		}
		if (support.due(140, 0)) {
			// Whirlpool: drag players in, hurt and slow them.
			this.playSound(SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 2.0F, 0.7F);
			for (ServerPlayerEntity player : support.playersNear(16.0)) {
				Vec3d pull = this.getPos().subtract(player.getPos()).normalize().multiply(1.1);
				player.setVelocity(pull.x, pull.y, pull.z);
				player.velocityModified = true;
				player.damage(this.getDamageSources().indirectMagic(this, this), 7.0F);
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
				world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP, player.getX(), player.getY(), player.getZ(), 30, 0.5, 1.0, 0.5, 0.1);
			}
		}
		if (support.due(180, 90)) {
			// Undertow: pull everyone down and blind them with ink.
			this.playSound(SoundEvents.ENTITY_GLOW_SQUID_SQUIRT, 2.0F, 0.5F);
			for (ServerPlayerEntity player : support.playersNear(20.0)) {
				player.setVelocity(player.getVelocity().x, -0.9, player.getVelocity().z);
				player.velocityModified = true;
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
				player.damage(this.getDamageSources().indirectMagic(this, this), 4.0F);
				world.spawnParticles(ParticleTypes.SQUID_INK, player.getX(), player.getEyeY(), player.getZ(), 40, 0.6, 0.6, 0.6, 0.05);
			}
		}
		if (support.due(300, 150) && this.getTarget() != null) {
			int nearby = world.getEntitiesByType(EntityType.GUARDIAN, this.getBoundingBox().expand(24.0), e -> true).size();
			support.summon(EntityType.GUARDIAN, Math.max(0, Math.min(2, 5 - nearby)));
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
