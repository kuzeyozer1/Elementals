package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.BreezeEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Tempest: a giant breeze. Throws players with gales and drags them in with a vortex. */
public class WindBossEntity extends BreezeEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.WIND);

	public WindBossEntity(EntityType<? extends BreezeEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 100;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return BreezeEntity.createBreezeAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 300.0)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 8.0)
			.add(EntityAttributes.GENERIC_ARMOR, 8.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
			.add(EntityAttributes.GENERIC_SCALE, 2.5);
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		int t = support.tick();
		ServerWorld world = (ServerWorld) this.getWorld();
		if (t % 120 == 0) {
			// Gale: throw nearby players up and away.
			world.spawnParticles(ParticleTypes.GUST_EMITTER_SMALL, this.getX(), this.getY() + 1.0, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			this.playSound(SoundEvents.ENTITY_BREEZE_WIND_BURST.value(), 3.0F, 0.6F);
			for (ServerPlayerEntity player : support.playersNear(10.0)) {
				Vec3d away = player.getPos().subtract(this.getPos()).multiply(1.0, 0.0, 1.0).normalize().multiply(1.6);
				player.setVelocity(away.x, 1.3, away.z);
				player.velocityModified = true;
				player.damage(this.getDamageSources().mobAttack(this), 4.0F);
			}
		}
		if (t % 200 == 100) {
			// Vortex: pull players in.
			this.playSound(SoundEvents.ENTITY_BREEZE_INHALE, 3.0F, 0.5F);
			for (ServerPlayerEntity player : support.playersNear(18.0)) {
				Vec3d pull = this.getPos().subtract(player.getPos()).normalize().multiply(1.2);
				player.setVelocity(pull.x, 0.4, pull.z);
				player.velocityModified = true;
				world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 15, 0.3, 0.5, 0.3, 0.05);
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
