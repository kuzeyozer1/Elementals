package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.registry.ModBlocks;
import com.kuzey.elementals.world.TempleState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Shared boss behaviour: the boss bar, the temple it guards, its drop, the second phase at half health,
 * staying near its temple and healing while nobody fights it.
 */
public class BossSupport {
	public static final double MAX_HEALTH = 300.0;
	private static final double LEASH_RANGE = 22.0;
	private static final double COMBAT_RANGE = 32.0;

	private final MobEntity boss;
	private final Element element;
	private final ServerBossBar bossBar;
	private final List<Scheduled> scheduled = new ArrayList<>();
	private BlockPos temple;
	private boolean phaseTwo;
	private int ticks;

	private record Scheduled(int dueTick, Runnable action) {
	}

	public BossSupport(MobEntity boss, Element element) {
		this.boss = boss;
		this.element = element;
		this.bossBar = new ServerBossBar(boss.getDisplayName(), element.barColor(), BossBar.Style.NOTCHED_10);
	}

	public void setTemple(BlockPos temple) {
		this.temple = temple.toImmutable();
	}

	public boolean isPhaseTwo() {
		return phaseTwo;
	}

	/** Attack intervals get a third shorter in the second phase. */
	public int every(int interval) {
		return phaseTwo ? Math.max(1, interval * 2 / 3) : interval;
	}

	/** Whether an attack with this interval (and offset) fires this tick. */
	public boolean due(int interval, int offset) {
		int period = every(interval);
		return ticks % period == offset % period;
	}

	public void schedule(int delay, Runnable action) {
		scheduled.add(new Scheduled(ticks + delay, action));
	}

	/**
	 * Runs once per boss tick. Returns true on the tick the boss enters its second phase,
	 * so the boss can start its phase-two effects.
	 */
	public boolean tick() {
		ticks++;
		bossBar.setPercent(boss.getHealth() / boss.getMaxHealth());
		if (!(boss.getEntityWorld() instanceof ServerWorld world)) {
			return false;
		}

		if (!scheduled.isEmpty()) {
			List<Scheduled> due = scheduled.stream().filter(s -> s.dueTick() <= ticks).toList();
			scheduled.removeAll(due);
			due.forEach(s -> s.action().run());
		}

		// Stay at the temple: anything that lures the boss away just brings it back.
		if (temple != null && boss.squaredDistanceTo(Vec3d.ofCenter(temple)) > LEASH_RANGE * LEASH_RANGE) {
			world.spawnParticles(ParticleTypes.REVERSE_PORTAL, boss.getX(), boss.getBodyY(0.5), boss.getZ(), 40, 0.5, 1.0, 0.5, 0.1);
			boss.requestTeleport(temple.getX() + 0.5, temple.getY() + 1.0, temple.getZ() + 0.5);
			boss.getNavigation().stop();
		}

		// Heal slowly while nobody is fighting it.
		if (ticks % 20 == 0 && playersNear(COMBAT_RANGE).isEmpty() && boss.getHealth() < boss.getMaxHealth()) {
			boss.heal(2.0F);
		}

		if (!phaseTwo && boss.getHealth() <= boss.getMaxHealth() / 2.0F) {
			phaseTwo = true;
			bossBar.setDarkenSky(true);
			world.playSound(null, boss.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, boss.getSoundCategory(), 3.0F, 0.8F);
			world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, boss.getX(), boss.getBodyY(0.5), boss.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			for (ServerPlayerEntity player : playersNear(COMBAT_RANGE)) {
				player.sendMessage(Text.literal(boss.getDisplayName().getString() + " is enraged!").formatted(element.formatting()), true);
			}
			return true;
		}
		return false;
	}

	/** Spawns helper mobs around the boss, aimed at its target. */
	public void summon(EntityType<? extends MobEntity> type, int count) {
		if (!(boss.getEntityWorld() instanceof ServerWorld world)) {
			return;
		}
		LivingEntity target = boss.getTarget();
		for (int i = 0; i < count; i++) {
			MobEntity mob = type.create(world, SpawnReason.MOB_SUMMONED);
			if (mob == null) {
				continue;
			}
			double angle = boss.getRandom().nextDouble() * Math.PI * 2.0;
			mob.refreshPositionAndAngles(boss.getX() + Math.cos(angle) * 3.0, boss.getY(), boss.getZ() + Math.sin(angle) * 3.0, 0.0F, 0.0F);
			mob.initialize(world, world.getLocalDifficulty(boss.getBlockPos()), SpawnReason.MOB_SUMMONED, null);
			if (target != null) {
				mob.setTarget(target);
			}
			world.spawnEntity(mob);
			world.spawnParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 0.5, mob.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
		}
	}

	public void setName(Text name) {
		bossBar.setName(name);
	}

	public void onStartedTracking(ServerPlayerEntity player) {
		bossBar.addPlayer(player);
	}

	public void onStoppedTracking(ServerPlayerEntity player) {
		bossBar.removePlayer(player);
	}

	public void write(WriteView view) {
		view.putNullable("Temple", BlockPos.CODEC, temple);
		view.putBoolean("PhaseTwo", phaseTwo);
	}

	public void read(ReadView view) {
		view.read("Temple", BlockPos.CODEC).ifPresent(pos -> temple = pos);
		phaseTwo = view.getBoolean("PhaseTwo", false);
		bossBar.setDarkenSky(phaseTwo);
		bossBar.setName(boss.getDisplayName());
	}

	/** Drops the element block(s) and marks the temple as cleared. */
	public void onDeath() {
		if (!(boss.getEntityWorld() instanceof ServerWorld world)) {
			return;
		}
		int count = element == Element.EARTH ? 3 : 1;
		ItemEntity drop = boss.dropStack(world, new ItemStack(ModBlocks.elementBlock(element), count));
		if (drop != null) {
			drop.setNeverDespawn();
			drop.setInvulnerable(true);
		}
		if (temple != null) {
			TempleState.get(world).markCleared(temple);
		}
		bossBar.clearPlayers();
	}

	/** Survival players near the boss that its area attacks can hit. */
	public List<ServerPlayerEntity> playersNear(double range) {
		if (!(boss.getEntityWorld() instanceof ServerWorld world)) {
			return List.of();
		}
		return world.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && p.squaredDistanceTo(boss) <= range * range);
	}
}
