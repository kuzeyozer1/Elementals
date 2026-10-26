package com.kuzey.eldoria.magic;

import com.kuzey.eldoria.registry.ModAttachments;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/** Mana, spell cooldowns and summoned spirits. Mana regenerates 2 per second, up to 100. */
public final class Mana {
	public static final float MAX = 100.0F;
	private static final Map<UUID, EnumMap<Spell, Long>> COOLDOWNS = new HashMap<>();
	private static final List<Summon> SUMMONS = new ArrayList<>();

	private record Summon(ServerWorld world, UUID entity, long expires) {
	}

	private Mana() {
	}

	public static float get(PlayerEntity player) {
		return player.getAttachedOrElse(ModAttachments.MANA, MAX);
	}

	public static void set(PlayerEntity player, float mana) {
		player.setAttached(ModAttachments.MANA, Math.max(0.0F, Math.min(MAX, mana)));
	}

	public static void add(PlayerEntity player, float amount) {
		set(player, get(player) + amount);
	}

	/** Ticks until a spell can be cast again by this player. */
	public static long cooldownLeft(PlayerEntity player, Spell spell, long now) {
		Long end = COOLDOWNS.computeIfAbsent(player.getUuid(), u -> new EnumMap<>(Spell.class)).get(spell);
		return end == null ? 0 : Math.max(0, end - now);
	}

	public static void startCooldown(PlayerEntity player, Spell spell, long now) {
		COOLDOWNS.computeIfAbsent(player.getUuid(), u -> new EnumMap<>(Spell.class)).put(spell, now + spell.cooldownTicks);
	}

	/** Removes a summoned creature after its time is up. */
	public static void addSummon(ServerWorld world, Entity entity, int ticks) {
		SUMMONS.add(new Summon(world, entity.getUuid(), world.getServer().getTicks() + ticks));
	}

	private static void tick(MinecraftServer server) {
		if (server.getTicks() % 10 == 0) {
			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
				if (get(player) < MAX && player.isAlive()) {
					add(player, 1.0F);
				}
			}
		}
		for (Iterator<Summon> it = SUMMONS.iterator(); it.hasNext(); ) {
			Summon summon = it.next();
			Entity entity = summon.world().getEntity(summon.entity());
			if (entity == null || !entity.isAlive()) {
				it.remove();
			} else if (server.getTicks() >= summon.expires()) {
				summon.world().spawnParticles(ParticleTypes.SOUL, entity.getX(), entity.getY() + 0.5, entity.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
				entity.discard();
				it.remove();
			}
		}
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Mana::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> COOLDOWNS.remove(handler.player.getUuid()));
	}
}
