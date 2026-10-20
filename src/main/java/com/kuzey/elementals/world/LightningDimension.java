package com.kuzey.elementals.world;

import com.kuzey.elementals.registry.ModBlocks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;

/** Frequent lightning in the Lightning Dimension. It is only for looks: it never hurts anything or starts fires. */
public final class LightningDimension {
	private static final int RANGE = 64;

	private LightningDimension() {
	}

	public static void register() {
		ServerTickEvents.END_WORLD_TICK.register(world -> {
			if (world.getRegistryKey() != ModBlocks.LIGHTNING_DIMENSION) {
				return;
			}
			Random random = world.getRandom();
			for (ServerPlayerEntity player : world.getPlayers()) {
				if (random.nextInt(60) == 0) {
					spawnCosmeticBolt(world, player.getBlockPos(), random);
				}
			}
		});
	}

	private static void spawnCosmeticBolt(ServerWorld world, BlockPos around, Random random) {
		int x = around.getX() + random.nextInt(RANGE * 2) - RANGE;
		int z = around.getZ() + random.nextInt(RANGE * 2) - RANGE;
		if (!world.isChunkLoaded(x >> 4, z >> 4)) {
			return;
		}
		int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
		LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.refreshPositionAfterTeleport(x + 0.5, y, z + 0.5);
			bolt.setCosmetic(true);
			world.spawnEntity(bolt);
		}
	}
}
