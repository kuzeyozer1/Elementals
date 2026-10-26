package com.kuzey.eldoria.magic;

import com.kuzey.eldoria.entity.SpellProjectileEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** What each spell does when a player casts it. */
public final class SpellCaster {
	private SpellCaster() {
	}

	/** Tries to cast a spell: checks mana and cooldown, then casts. Returns whether it was cast. */
	public static boolean tryCast(ServerPlayerEntity player, Spell spell) {
		ServerWorld world = player.getEntityWorld();
		long now = world.getServer().getTicks();
		long left = Mana.cooldownLeft(player, spell, now);
		if (left > 0) {
			player.sendMessage(Text.literal(spell.displayName + " recharges in " + (left + 19) / 20 + "s").formatted(net.minecraft.util.Formatting.GRAY), true);
			return false;
		}
		boolean free = player.isCreative();
		if (!free && Mana.get(player) < spell.manaCost) {
			player.sendMessage(Text.literal("Not enough mana for " + spell.displayName).formatted(net.minecraft.util.Formatting.BLUE), true);
			world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.4F, 1.6F);
			return false;
		}
		if (!cast(player, world, spell)) {
			return false;
		}
		if (!free) {
			Mana.add(player, -spell.manaCost);
		}
		Mana.startCooldown(player, spell, now);
		return true;
	}

	private static boolean cast(ServerPlayerEntity player, ServerWorld world, Spell spell) {
		Vec3d look = player.getRotationVector();
		switch (spell) {
			case ARCANE_BOLT -> {
				shoot(player, world, SpellProjectileEntity.Kind.ARCANE, 2.2);
				world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, SoundCategory.PLAYERS, 0.8F, 1.6F);
			}
			case FIREBALL -> {
				shoot(player, world, SpellProjectileEntity.Kind.FIRE, 1.3);
				world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.0F, 0.9F);
			}
			case FROST_NOVA -> {
				for (LivingEntity target : targetsAround(player, world, player.getEntityPos(), 6.0)) {
					target.damage(world, world.getDamageSources().indirectMagic(player, player), 5.0F);
					target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 2), player);
					target.setFrozenTicks(Math.max(target.getFrozenTicks(), 160));
				}
				for (int i = 0; i < 72; i++) {
					double angle = i * Math.PI * 2 / 72;
					for (double r = 1.5; r <= 6.0; r += 1.5) {
						world.spawnParticles(ParticleTypes.SNOWFLAKE, player.getX() + Math.cos(angle) * r, player.getY() + 0.3, player.getZ() + Math.sin(angle) * r,
							1, 0.0, 0.1, 0.0, 0.01);
					}
				}
				world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.0F, 0.6F);
				world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.PLAYERS, 1.0F, 1.0F);
			}
			case BLINK -> {
				HitResult hit = player.raycast(18.0, 0.0F, false);
				Vec3d target;
				if (hit.getType() == HitResult.Type.BLOCK) {
					BlockHitResult blockHit = (BlockHitResult) hit;
					BlockPos pos = blockHit.getBlockPos().offset(blockHit.getSide());
					target = Vec3d.ofBottomCenter(pos);
				} else {
					target = player.getEyePos().add(look.multiply(18.0)).subtract(0, player.getStandingEyeHeight(), 0);
				}
				world.spawnParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 40, 0.3, 0.6, 0.3, 0.05);
				world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.2F);
				player.requestTeleport(target.x, target.y, target.z);
				player.onLanding();
				world.spawnParticles(ParticleTypes.PORTAL, target.x, target.y + 1, target.z, 60, 0.3, 0.6, 0.3, 0.4);
				world.playSound(null, BlockPos.ofFloored(target), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.2F);
			}
			case HEAL -> {
				player.heal(8.0F);
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 0));
				world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 8, 0.5, 0.5, 0.5, 0.0);
				world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1, player.getZ(), 30, 0.6, 0.8, 0.6, 0.0);
				world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 1.5F, 1.4F);
			}
			case CHAIN_LIGHTNING -> {
				return chainLightning(player, world, look);
			}
			case LEVITATE -> {
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 18, 9));
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 240, 0));
				world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 30, 0.5, 0.1, 0.5, 0.05);
				world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_BREEZE_JUMP, SoundCategory.PLAYERS, 1.0F, 1.0F);
			}
			case SPIRIT_WOLVES -> {
				for (int i = 0; i < 3; i++) {
					WolfEntity wolf = EntityType.WOLF.create(world, SpawnReason.MOB_SUMMONED);
					if (wolf == null) {
						continue;
					}
					double angle = i * Math.PI * 2 / 3;
					wolf.refreshPositionAndAngles(player.getX() + Math.cos(angle) * 1.5, player.getY(), player.getZ() + Math.sin(angle) * 1.5, player.getYaw(), 0.0F);
					((TameableEntity) wolf).setTamedBy(player);
					wolf.setCustomName(Text.literal("Spirit Wolf").formatted(net.minecraft.util.Formatting.AQUA));
					wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 800, 0, false, false));
					wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 800, 1, false, false));
					wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 800, 1, false, false));
					world.spawnEntity(wolf);
					Mana.addSummon(world, wolf, 800);
					world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 15, 0.3, 0.4, 0.3, 0.02);
				}
				world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.PLAYERS, 1.0F, 1.3F);
			}
		}
		return true;
	}

	private static void shoot(ServerPlayerEntity player, ServerWorld world, SpellProjectileEntity.Kind kind, double speed) {
		Vec3d look = player.getRotationVector();
		SpellProjectileEntity projectile = new SpellProjectileEntity(world, player, kind);
		Vec3d start = player.getEyePos().add(look.multiply(0.6)).subtract(0, 0.15, 0);
		projectile.setPosition(start);
		projectile.launch(look.multiply(speed));
		world.spawnEntity(projectile);
	}

	private static boolean chainLightning(ServerPlayerEntity player, ServerWorld world, Vec3d look) {
		// The first target is the closest enemy roughly where the player looks.
		LivingEntity first = targetsAround(player, world, player.getEntityPos(), 18.0).stream()
			.filter(e -> e.getEyePos().subtract(player.getEyePos()).normalize().dotProduct(look) > 0.93)
			.filter(player::canSee)
			.min(Comparator.comparingDouble(player::squaredDistanceTo))
			.orElse(null);
		if (first == null) {
			player.sendMessage(Text.literal("No target for Chain Lightning").formatted(net.minecraft.util.Formatting.YELLOW), true);
			return false;
		}
		List<LivingEntity> hit = new ArrayList<>();
		Vec3d from = player.getEyePos().subtract(0, 0.3, 0);
		LivingEntity current = first;
		while (current != null && hit.size() < 5) {
			hit.add(current);
			Vec3d to = current.getEntityPos().add(0, current.getHeight() * 0.6, 0);
			zap(world, from, to);
			current.damage(world, world.getDamageSources().indirectMagic(player, player), 7.0F);
			world.playSound(null, current.getBlockPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.PLAYERS, 0.6F, 1.6F);
			from = to;
			LivingEntity last = current;
			current = targetsAround(player, world, last.getEntityPos(), 8.0).stream()
				.filter(e -> !hit.contains(e))
				.min(Comparator.comparingDouble(last::squaredDistanceTo))
				.orElse(null);
		}
		world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 0.5F, 1.8F);
		return true;
	}

	/** A jagged line of sparks between two points. */
	public static void zap(ServerWorld world, Vec3d from, Vec3d to) {
		Vec3d delta = to.subtract(from);
		int steps = Math.max(4, (int) (delta.length() * 4));
		ParticleEffect dust = new DustParticleEffect(0xFFF59D, 1.2F);
		for (int i = 0; i <= steps; i++) {
			Vec3d p = from.add(delta.multiply(i / (double) steps));
			double jitter = (i == 0 || i == steps) ? 0 : 0.18;
			world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, jitter, jitter, jitter, 0.0);
			world.spawnParticles(dust, p.x, p.y, p.z, 1, jitter, jitter, jitter, 0.0);
		}
	}

	/** Living things near a point that a spell can hit: not the caster, not their spirit wolves or other pets. */
	public static List<LivingEntity> targetsAround(ServerPlayerEntity caster, ServerWorld world, Vec3d center, double radius) {
		return world.getEntitiesByClass(LivingEntity.class, new Box(center, center).expand(radius), e -> e != caster && e.isAlive()
			&& !e.isSpectator() && e.squaredDistanceTo(center) <= radius * radius
			&& !(e instanceof TameableEntity tame && caster.equals(tame.getOwner()))
			&& !(e instanceof ServerPlayerEntity p && p.isCreative()));
	}

	public static boolean isTargetable(Entity entity) {
		return entity instanceof LivingEntity living && living.isAlive();
	}
}
