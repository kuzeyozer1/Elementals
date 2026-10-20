package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Inferno Lord: a giant blaze. Fireball volleys, a burning shockwave, fireball rain and fire pools; calls blazes when enraged. */
public class FireBossEntity extends BlazeEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.FIRE);

	public FireBossEntity(EntityType<? extends BlazeEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 150;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return BlazeEntity.createBlazeAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, BossSupport.MAX_HEALTH)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 14.0)
			.add(EntityAttributes.GENERIC_ARMOR, 12.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
			.add(EntityAttributes.GENERIC_SCALE, 2.5);
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		ServerWorld world = (ServerWorld) this.getWorld();
		if (support.tick()) {
			support.summon(EntityType.BLAZE, 2);
		}
		LivingEntity target = this.getTarget();
		if (support.due(50, 0) && target != null && this.canSee(target)) {
			Vec3d eye = this.getEyePos();
			int spread = support.isPhaseTwo() ? 2 : 1;
			for (int i = -spread; i <= spread; i++) {
				Vec3d dir = target.getEyePos().subtract(eye).normalize().rotateY(i * 0.15F);
				SmallFireballEntity fireball = new SmallFireballEntity(world, this, dir);
				fireball.setPosition(eye.x, eye.y - 0.5, eye.z);
				world.spawnEntity(fireball);
			}
			this.playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 2.0F, 0.6F);
		}
		if (support.due(100, 25)) {
			// Flame Nova
			world.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 250, 4.0, 1.0, 4.0, 0.1);
			this.playSound(SoundEvents.ENTITY_BLAZE_BURN, 3.0F, 0.5F);
			for (ServerPlayerEntity player : support.playersNear(8.0)) {
				player.damage(this.getDamageSources().mobAttack(this), 8.0F);
				player.setOnFireFor(6.0F);
			}
		}
		if (support.due(140, 70)) {
			// Fireball Rain: fireballs fall from the ceiling onto every player.
			for (ServerPlayerEntity player : support.playersNear(24.0)) {
				for (int i = 0; i < 6; i++) {
					double x = player.getX() + this.random.nextDouble() * 6.0 - 3.0;
					double z = player.getZ() + this.random.nextDouble() * 6.0 - 3.0;
					SmallFireballEntity fireball = new SmallFireballEntity(world, this, new Vec3d(0.0, -1.0, 0.0));
					fireball.setPosition(x, player.getY() + 8.0, z);
					world.spawnEntity(fireball);
				}
			}
			this.playSound(SoundEvents.ENTITY_GHAST_SHOOT, 2.0F, 0.5F);
		}
		if (support.due(180, 120)) {
			// Fire Pools around each player.
			for (ServerPlayerEntity player : support.playersNear(24.0)) {
				for (int i = 0; i < 6; i++) {
					BlockPos pos = player.getBlockPos().add(this.random.nextInt(5) - 2, 0, this.random.nextInt(5) - 2);
					if (world.getBlockState(pos).isAir() && world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
						world.setBlockState(pos, AbstractFireBlock.getState(world, pos));
					}
				}
			}
		}
	}

	@Override
	public boolean hurtByWater() {
		return false;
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
