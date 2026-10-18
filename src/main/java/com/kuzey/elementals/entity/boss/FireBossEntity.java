package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Inferno Lord: a giant blaze. Fireball volleys and a burning shockwave. */
public class FireBossEntity extends BlazeEntity implements ElementBoss {
	private final BossSupport support = new BossSupport(this, Element.FIRE);

	public FireBossEntity(EntityType<? extends BlazeEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 100;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return BlazeEntity.createBlazeAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 300.0)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 10.0)
			.add(EntityAttributes.GENERIC_ARMOR, 10.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
			.add(EntityAttributes.GENERIC_SCALE, 2.5);
	}

	@Override
	public BossSupport getBossSupport() {
		return support;
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		int t = support.tick();
		ServerWorld world = (ServerWorld) this.getWorld();
		LivingEntity target = this.getTarget();
		if (t % 60 == 0 && target != null && this.canSee(target)) {
			Vec3d eye = this.getEyePos();
			for (int i = -1; i <= 1; i++) {
				Vec3d dir = target.getEyePos().subtract(eye).normalize().rotateY(i * 0.15F);
				SmallFireballEntity fireball = new SmallFireballEntity(world, this, dir);
				fireball.setPosition(eye.x, eye.y - 0.5, eye.z);
				world.spawnEntity(fireball);
			}
			this.playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 2.0F, 0.6F);
		}
		if (t % 100 == 0) {
			// Flame Nova
			world.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 200, 4.0, 1.0, 4.0, 0.1);
			this.playSound(SoundEvents.ENTITY_BLAZE_BURN, 3.0F, 0.5F);
			for (ServerPlayerEntity player : support.playersNear(8.0)) {
				player.damage(this.getDamageSources().mobAttack(this), 6.0F);
				player.setOnFireFor(5.0F);
			}
		}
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

	@Override
	public boolean hurtByWater() {
		return false;
	}
}
