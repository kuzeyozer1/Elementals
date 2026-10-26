package com.kuzey.eldoria.entity;

import com.kuzey.eldoria.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ExplosiveProjectileEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** A spell in flight: an arcane bolt, a fireball or the Archmage's shadow bolt. It is drawn only with particles. */
public class SpellProjectileEntity extends ExplosiveProjectileEntity {
	private static final TrackedData<Integer> KIND = DataTracker.registerData(SpellProjectileEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final int LIFETIME = 80;

	public enum Kind {
		ARCANE(6.0F, new DustParticleEffect(0xC77DFF, 1.4F), ParticleTypes.WITCH),
		FIRE(8.0F, ParticleTypes.FLAME, ParticleTypes.LAVA),
		SHADOW(7.0F, new DustParticleEffect(0x3A0CA3, 1.6F), ParticleTypes.SQUID_INK);

		final float damage;
		final ParticleEffect trail;
		final ParticleEffect sparkle;

		Kind(float damage, ParticleEffect trail, ParticleEffect sparkle) {
			this.damage = damage;
			this.trail = trail;
			this.sparkle = sparkle;
		}
	}

	public SpellProjectileEntity(EntityType<? extends SpellProjectileEntity> type, World world) {
		super(type, world);
		this.accelerationPower = 0.0;
	}

	public SpellProjectileEntity(World world, LivingEntity owner, Kind kind) {
		this(ModEntities.SPELL_PROJECTILE, world);
		this.setOwner(owner);
		this.dataTracker.set(KIND, kind.ordinal());
	}

	public void launch(Vec3d velocity) {
		this.accelerationPower = 0.0;
		this.setVelocity(velocity);
	}

	public Kind getKind() {
		return Kind.values()[Math.floorMod(this.dataTracker.get(KIND), Kind.values().length)];
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(KIND, 0);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.getEntityWorld().isClient()) {
			Kind kind = this.getKind();
			Vec3d pos = this.getEntityPos();
			Vec3d v = this.getVelocity();
			for (int i = 0; i < 4; i++) {
				double t = i / 4.0;
				this.getEntityWorld().addParticleClient(kind.trail, pos.x - v.x * t, pos.y + 0.15 - v.y * t, pos.z - v.z * t, 0, 0, 0);
			}
			if (this.random.nextInt(3) == 0) {
				this.getEntityWorld().addParticleClient(kind.sparkle, pos.x, pos.y + 0.15, pos.z, 0, 0, 0);
			}
		} else if (this.age > LIFETIME) {
			this.discard();
		}
	}

	@Override
	protected ParticleEffect getParticleType() {
		return null;
	}

	@Override
	protected boolean isBurning() {
		return false;
	}

	@Override
	protected float getDrag() {
		return 1.0F;
	}

	@Override
	protected float getDragInWater() {
		return 0.9F;
	}

	@Override
	protected boolean canHit(Entity entity) {
		return super.canHit(entity) && !(entity instanceof SpellProjectileEntity);
	}

	@Override
	protected void onEntityHit(EntityHitResult hit) {
		super.onEntityHit(hit);
		if (this.getEntityWorld() instanceof ServerWorld world) {
			Entity target = hit.getEntity();
			Kind kind = this.getKind();
			target.damage(world, world.getDamageSources().indirectMagic(this, this.getOwner()), kind.damage);
			if (kind == Kind.FIRE) {
				target.setOnFireFor(4.0F);
			}
		}
	}

	@Override
	protected void onCollision(HitResult hit) {
		super.onCollision(hit);
		if (this.getEntityWorld() instanceof ServerWorld world) {
			Vec3d p = this.getEntityPos();
			switch (this.getKind()) {
				case FIRE -> world.createExplosion(this, world.getDamageSources().indirectMagic(this, this.getOwner()), null,
					p.x, p.y, p.z, 1.6F, false, World.ExplosionSourceType.NONE);
				case ARCANE -> world.spawnParticles(ParticleTypes.WITCH, p.x, p.y, p.z, 20, 0.3, 0.3, 0.3, 0.1);
				case SHADOW -> world.spawnParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 20, 0.3, 0.3, 0.3, 0.05);
			}
			this.discard();
		}
	}

	@Override
	protected void writeCustomData(WriteView view) {
		super.writeCustomData(view);
		view.putInt("kind", this.dataTracker.get(KIND));
	}

	@Override
	protected void readCustomData(ReadView view) {
		super.readCustomData(view);
		this.dataTracker.set(KIND, view.getInt("kind", 0));
	}
}
