package com.kuzey.eldoria.entity;

import com.kuzey.eldoria.magic.SpellCaster;
import com.kuzey.eldoria.registry.ModEntities;
import com.kuzey.eldoria.registry.ModItems;
import java.util.List;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Malakar the Archmage, master of the wizard towers. On top of the evoker's fangs and vexes he throws shadow bolts and
 * fireballs, blinks around his tower and freezes anyone who comes close. At half health he calls Shades and his
 * spells come faster, and he arcs chain lightning through everyone nearby.
 */
public class ArchmageEntity extends EvokerEntity {
	private static final double LEASH = 20.0;
	private static final double ARENA = 32.0;
	private final ServerBossBar bossBar = new ServerBossBar(Text.literal("Malakar the Archmage"), BossBar.Color.PURPLE, BossBar.Style.NOTCHED_10);
	private BlockPos home;
	private boolean enraged;
	private int ticks;

	public ArchmageEntity(EntityType<? extends EvokerEntity> type, World world) {
		super(type, world);
		this.experiencePoints = 200;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return EvokerEntity.createEvokerAttributes()
			.add(EntityAttributes.MAX_HEALTH, 320.0)
			.add(EntityAttributes.ARMOR, 10.0)
			.add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.8)
			.add(EntityAttributes.FOLLOW_RANGE, 40.0)
			.add(EntityAttributes.MOVEMENT_SPEED, 0.45)
			.add(EntityAttributes.SCALE, 1.5);
	}

	public void setHome(BlockPos pos) {
		this.home = pos.toImmutable();
	}

	private boolean due(int interval, int offset) {
		int period = enraged ? Math.max(1, interval * 2 / 3) : interval;
		return ticks % period == offset % period;
	}

	private List<ServerPlayerEntity> playersNear(ServerWorld world, double range) {
		return world.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && p.squaredDistanceTo(this) < range * range);
	}

	@Override
	protected void mobTick(ServerWorld world) {
		super.mobTick(world);
		ticks++;
		bossBar.setPercent(this.getHealth() / this.getMaxHealth());

		if (home != null && this.squaredDistanceTo(Vec3d.ofCenter(home)) > LEASH * LEASH) {
			blinkTo(world, Vec3d.ofBottomCenter(home.up()));
		}
		List<ServerPlayerEntity> fighters = playersNear(world, ARENA);
		if (fighters.isEmpty()) {
			if (ticks % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
				this.heal(4.0F);
			}
			return;
		}

		if (!enraged && this.getHealth() <= this.getMaxHealth() / 2.0F) {
			enraged = true;
			bossBar.setDarkenSky(true);
			bossBar.setColor(BossBar.Color.RED);
			world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 3.0F, 1.2F);
			world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getBodyY(0.5), this.getZ(), 1, 0, 0, 0, 0);
			for (ServerPlayerEntity player : fighters) {
				player.sendMessage(Text.literal("Malakar: \"Enough! Witness true power!\"").formatted(Formatting.DARK_PURPLE), false);
			}
			summonShades(world, 3);
			this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, -1, 0));
		}

		LivingEntity target = this.getTarget();
		if (target != null && this.canSee(target)) {
			this.getLookControl().lookAt(target);
			if (due(30, 0)) {
				castBolt(world, target, this.random.nextInt(3) == 0 ? SpellProjectileEntity.Kind.FIRE : SpellProjectileEntity.Kind.SHADOW, 0.0);
			}
			if (due(110, 55)) {
				for (int i = -1; i <= 1; i++) {
					castBolt(world, target, SpellProjectileEntity.Kind.FIRE, i * 0.25);
				}
			}
		}
		if (due(150, 75)) {
			// Blink to a random spot around the tower.
			Vec3d center = home != null ? Vec3d.ofBottomCenter(home.up()) : this.getEntityPos();
			double angle = this.random.nextDouble() * Math.PI * 2;
			blinkTo(world, center.add(Math.cos(angle) * 5, 0, Math.sin(angle) * 5));
		}
		if (due(90, 20) && !playersNear(world, 6.0).isEmpty()) {
			frostNova(world);
		}
		if (enraged && due(200, 100)) {
			Vec3d from = this.getEyePos();
			for (ServerPlayerEntity player : playersNear(world, 20.0)) {
				Vec3d to = player.getEntityPos().add(0, 1, 0);
				SpellCaster.zap(world, from, to);
				player.damage(world, world.getDamageSources().indirectMagic(this, this), 6.0F);
				from = to;
			}
			world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.HOSTILE, 1.0F, 1.6F);
		}
		if (enraged && due(400, 300)) {
			summonShades(world, 2);
		}
	}

	private void castBolt(ServerWorld world, LivingEntity target, SpellProjectileEntity.Kind kind, double spread) {
		Vec3d start = this.getEyePos();
		Vec3d aim = target.getEntityPos().add(0, target.getHeight() * 0.5, 0).subtract(start).normalize();
		Vec3d side = new Vec3d(-aim.z, 0, aim.x).multiply(spread);
		SpellProjectileEntity bolt = new SpellProjectileEntity(world, this, kind);
		bolt.setPosition(start.add(aim.multiply(1.2)));
		bolt.launch(aim.add(side).normalize().multiply(kind == SpellProjectileEntity.Kind.FIRE ? 1.1 : 1.6));
		world.spawnEntity(bolt);
		world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, SoundCategory.HOSTILE, 1.0F, 0.8F);
	}

	private void blinkTo(ServerWorld world, Vec3d to) {
		world.spawnParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getBodyY(0.5), this.getZ(), 50, 0.5, 1.0, 0.5, 0.1);
		this.requestTeleport(to.x, to.y, to.z);
		this.getNavigation().stop();
		world.spawnParticles(ParticleTypes.PORTAL, to.x, to.y + 1, to.z, 60, 0.5, 1.0, 0.5, 0.5);
		world.playSound(null, BlockPos.ofFloored(to), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 1.0F, 0.7F);
	}

	private void frostNova(ServerWorld world) {
		for (ServerPlayerEntity player : playersNear(world, 6.0)) {
			player.damage(world, world.getDamageSources().indirectMagic(this, this), 6.0F);
			player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 2), this);
			player.setFrozenTicks(Math.max(player.getFrozenTicks(), 140));
		}
		for (int i = 0; i < 60; i++) {
			double angle = i * Math.PI * 2 / 60;
			for (double r = 2; r <= 6; r += 2) {
				world.spawnParticles(ParticleTypes.SNOWFLAKE, this.getX() + Math.cos(angle) * r, this.getY() + 0.3, this.getZ() + Math.sin(angle) * r, 1, 0, 0.1, 0, 0.01);
			}
		}
		world.playSound(null, this.getBlockPos(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 1.5F, 0.5F);
	}

	private void summonShades(ServerWorld world, int count) {
		for (int i = 0; i < count; i++) {
			MobEntity shade = ModEntities.SHADE.create(world, SpawnReason.MOB_SUMMONED);
			if (shade == null) {
				continue;
			}
			double angle = i * Math.PI * 2 / count;
			shade.refreshPositionAndAngles(this.getX() + Math.cos(angle) * 3, this.getY(), this.getZ() + Math.sin(angle) * 3, 0, 0);
			shade.initialize(world, world.getLocalDifficulty(this.getBlockPos()), SpawnReason.MOB_SUMMONED, null);
			if (this.getTarget() != null) {
				shade.setTarget(this.getTarget());
			}
			world.spawnEntity(shade);
			world.spawnParticles(ParticleTypes.SQUID_INK, shade.getX(), shade.getY() + 1, shade.getZ(), 20, 0.3, 0.8, 0.3, 0.02);
		}
	}

	@Override
	public void onDeath(DamageSource damageSource) {
		super.onDeath(damageSource);
		if (this.getEntityWorld() instanceof ServerWorld world) {
			for (ItemStack stack : List.of(new ItemStack(ModItems.ARCHMAGE_STAFF), new ItemStack(ModItems.ARCHMAGE_HEART),
				new ItemStack(ModItems.MITHRIL_INGOT, 6), new ItemStack(ModItems.MANA_POTION, 4))) {
				ItemEntity drop = this.dropStack(world, stack);
				if (drop != null) {
					drop.setNeverDespawn();
					drop.setInvulnerable(true);
				}
			}
			for (ServerPlayerEntity player : playersNear(world, 48.0)) {
				player.sendMessage(Text.literal("Malakar the Archmage has fallen!").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), false);
			}
		}
	}

	@Override
	public boolean cannotDespawn() {
		return true;
	}

	@Override
	public void onStartedTrackingBy(ServerPlayerEntity player) {
		super.onStartedTrackingBy(player);
		bossBar.addPlayer(player);
	}

	@Override
	public void onStoppedTrackingBy(ServerPlayerEntity player) {
		super.onStoppedTrackingBy(player);
		bossBar.removePlayer(player);
	}

	@Override
	protected void writeCustomData(WriteView view) {
		super.writeCustomData(view);
		view.putNullable("Home", BlockPos.CODEC, home);
		view.putBoolean("Enraged", enraged);
	}

	@Override
	protected void readCustomData(ReadView view) {
		super.readCustomData(view);
		view.read("Home", BlockPos.CODEC).ifPresent(pos -> home = pos);
		enraged = view.getBoolean("Enraged", false);
		bossBar.setDarkenSky(enraged);
	}
}
