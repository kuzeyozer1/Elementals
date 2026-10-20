package com.kuzey.elementals.world;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.registry.ModWorldgen;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.World;
import net.minecraft.world.StructurePresence;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.gen.chunk.placement.StructurePlacement;
import net.minecraft.world.gen.chunk.placement.StructurePlacementCalculator;
import net.minecraft.world.gen.structure.Structure;

/** Finds the nearest temple in a dimension whose boss has not been defeated yet. */
public final class TempleLocator {
	private static final int RING_RADIUS = 12;
	private static final double RECHECK_DISTANCE = 48.0;

	private record CachedResult(RegistryKey<World> dimension, BlockPos searchedFrom, int version, BlockPos result) {
	}

	private static final Map<UUID, CachedResult> CACHE = new HashMap<>();

	private TempleLocator() {
	}

	public static BlockPos nearestTemple(ServerWorld world, ServerPlayerEntity player) {
		BlockPos from = player.getBlockPos();
		CachedResult cached = CACHE.get(player.getUuid());
		if (cached != null
			&& cached.dimension() == world.getRegistryKey()
			&& cached.version() == TempleState.version()
			&& cached.searchedFrom().getSquaredDistance(from.getX(), cached.searchedFrom().getY(), from.getZ()) < RECHECK_DISTANCE * RECHECK_DISTANCE) {
			return cached.result();
		}
		BlockPos result = search(world, from);
		CACHE.put(player.getUuid(), new CachedResult(world.getRegistryKey(), from, TempleState.version(), result));
		return result;
	}

	private static BlockPos search(ServerWorld world, BlockPos from) {
		Registry<Structure> registry = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
		StructurePlacementCalculator calculator = world.getChunkManager().getStructurePlacementCalculator();
		StructureAccessor accessor = world.getStructureAccessor();
		TempleState state = TempleState.get(world);
		ChunkPos center = new ChunkPos(from);

		Map<RegistryEntry<Structure>, List<StructurePlacement>> placements = new HashMap<>();
		for (Element element : Element.values()) {
			Optional<RegistryEntry.Reference<Structure>> entry = registry.getOptional(ModWorldgen.templeKey(element));
			entry.ifPresent(e -> {
				List<StructurePlacement> list = calculator.getPlacements(e);
				if (!list.isEmpty()) {
					placements.put(e, list);
				}
			});
		}
		if (placements.isEmpty()) {
			return null;
		}

		for (int ring = 0; ring <= RING_RADIUS; ring++) {
			BlockPos best = null;
			double bestDistance = Double.MAX_VALUE;
			for (Map.Entry<RegistryEntry<Structure>, List<StructurePlacement>> entry : placements.entrySet()) {
				for (StructurePlacement placement : entry.getValue()) {
					if (!(placement instanceof RandomSpreadStructurePlacement spread)) {
						continue;
					}
					int spacing = spread.getSpacing();
					for (int dx = -ring; dx <= ring; dx++) {
						for (int dz = -ring; dz <= ring; dz++) {
							if (Math.abs(dx) != ring && Math.abs(dz) != ring) {
								continue;
							}
							ChunkPos start = spread.getStartChunk(calculator.getStructureSeed(), center.x + spacing * dx, center.z + spacing * dz);
							if (state.isCleared(start) || !hasTemple(world, accessor, entry.getKey().value(), spread, start)) {
								continue;
							}
							BlockPos pos = new BlockPos(start.getCenterX(), from.getY(), start.getCenterZ());
							double distance = pos.getSquaredDistance(from);
							if (distance < bestDistance) {
								bestDistance = distance;
								best = pos;
							}
						}
					}
				}
			}
			if (best != null) {
				return best;
			}
		}
		return null;
	}

	private static boolean hasTemple(ServerWorld world, StructureAccessor accessor, Structure structure, StructurePlacement placement, ChunkPos pos) {
		StructurePresence presence = accessor.getStructurePresence(pos, structure, placement, false);
		if (presence == StructurePresence.START_NOT_PRESENT) {
			return false;
		}
		if (presence == StructurePresence.START_PRESENT) {
			return true;
		}
		Chunk chunk = world.getChunk(pos.x, pos.z, ChunkStatus.STRUCTURE_STARTS);
		StructureStart start = accessor.getStructureStart(ChunkSectionPos.from(chunk), structure, chunk);
		return start != null && start.hasChildren();
	}
}
