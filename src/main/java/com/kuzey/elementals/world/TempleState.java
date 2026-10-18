package com.kuzey.elementals.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;

/** Remembers which temples (by the chunk their core is in) have had their boss defeated, per dimension. */
public class TempleState extends PersistentState {
	private static final String KEY = "elementals_temples";
	private static final PersistentState.Type<TempleState> TYPE = new PersistentState.Type<>(TempleState::new, TempleState::fromNbt, null);

	/** Bumped whenever a temple is cleared, so cached compass targets can be refreshed. */
	private static int version;

	private final LongSet cleared = new LongOpenHashSet();

	public static TempleState get(ServerWorld world) {
		return world.getPersistentStateManager().getOrCreate(TYPE, KEY);
	}

	public static int version() {
		return version;
	}

	public boolean isCleared(ChunkPos templeChunk) {
		return cleared.contains(templeChunk.toLong());
	}

	public void markCleared(BlockPos corePos) {
		if (cleared.add(new ChunkPos(corePos).toLong())) {
			version++;
			markDirty();
		}
	}

	private static TempleState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		TempleState state = new TempleState();
		for (long value : nbt.getLongArray("cleared")) {
			state.cleared.add(value);
		}
		return state;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		nbt.put("cleared", new NbtLongArray(cleared.toLongArray()));
		return nbt;
	}
}
