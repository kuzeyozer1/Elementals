package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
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
import net.minecraft.world.World;

/** Behemoth: a giant ravager. Earthquakes and stone skin. */
public class EarthBossEntity extends RavagerEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.EARTH);

	public EarthBossEntity(EntityType<? extends RavagerEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 100;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return RavagerEntity.createRavagerAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 300.0)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 15.0)
			.add(EntityAttributes.GENERIC_ARMOR, 15.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
			.add(EntityAttributes.GENERIC_SCALE, 1.5);
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		int t = support.tick();
		ServerWorld world = (ServerWorld) this.getWorld();
		if (t % 120 == 0 && this.isOnGround()) {
			// Earthquake: hurts and slows players standing on the ground nearby.
			this.playSound(SoundEvents.ENTITY_RAVAGER_ROAR, 3.0F, 0.6F);
			world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.DIRT.getDefaultState()),
				this.getX(), this.getY() + 0.2, this.getZ(), 300, 6.0, 0.2, 6.0, 0.2);
			for (ServerPlayerEntity player : support.playersNear(10.0)) {
				if (player.isOnGround()) {
					player.damage(this.getDamageSources().mobAttack(this), 6.0F);
					player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
					player.setVelocity(player.getVelocity().x, 0.6, player.getVelocity().z);
					player.velocityModified = true;
				}
			}
		}
		if (t % 200 == 100) {
			// Stone Skin
			this.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 1));
			this.playSound(SoundEvents.BLOCK_STONE_PLACE, 3.0F, 0.5F);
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
