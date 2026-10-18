package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.GuardianEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Leviathan: a giant elder guardian. Whirlpools and guardian reinforcements. */
public class WaterBossEntity extends ElderGuardianEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.WATER);

	public WaterBossEntity(EntityType<? extends ElderGuardianEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 100;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return ElderGuardianEntity.createElderGuardianAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 300.0)
			.add(EntityAttributes.GENERIC_ARMOR, 8.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
			.add(EntityAttributes.GENERIC_SCALE, 1.5);
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		int t = support.tick();
		ServerWorld world = (ServerWorld) this.getWorld();
		if (t % 140 == 0) {
			// Whirlpool: drag players in, hurt and slow them.
			this.playSound(SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 2.0F, 0.7F);
			for (ServerPlayerEntity player : support.playersNear(16.0)) {
				Vec3d pull = this.getPos().subtract(player.getPos()).normalize().multiply(1.0);
				player.setVelocity(pull.x, pull.y, pull.z);
				player.velocityModified = true;
				player.damage(this.getDamageSources().indirectMagic(this, this), 5.0F);
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
				world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP, player.getX(), player.getY(), player.getZ(), 30, 0.5, 1.0, 0.5, 0.1);
			}
		}
		if (t % 300 == 150 && this.getTarget() != null) {
			// Call two guardians, up to four around.
			int nearby = world.getEntitiesByType(EntityType.GUARDIAN, this.getBoundingBox().expand(24.0), e -> true).size();
			for (int i = nearby; i < Math.min(nearby + 2, 4); i++) {
				GuardianEntity guardian = EntityType.GUARDIAN.create(world);
				if (guardian != null) {
					guardian.refreshPositionAndAngles(this.getX() + this.random.nextInt(5) - 2, this.getY(), this.getZ() + this.random.nextInt(5) - 2, 0.0F, 0.0F);
					guardian.initialize(world, world.getLocalDifficulty(this.getBlockPos()), SpawnReason.MOB_SUMMONED, null);
					world.spawnEntity(guardian);
				}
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
