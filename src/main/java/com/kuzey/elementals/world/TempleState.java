package com.kuzey.elementals.world;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

/** Remembers which temples (by the chunk their core is in) have had their boss defeated, per dimension. */
public class TempleState extends PersistentState {
	private static final Codec<TempleState> CODEC = Codec.LONG.listOf().fieldOf("cleared").codec()
		.xmap(TempleState::new, state -> List.copyOf(state.cleared));
	private static final PersistentStateType<TempleState> TYPE = new PersistentStateType<>("elementals_temples", TempleState::new, CODEC, null);

	/** Bumped whenever a temple is cleared, so cached compass targets can be refreshed. */
	private static int version;

	private final LongSet cleared = new LongOpenHashSet();

	public TempleState() {
	}

	private TempleState(List<Long> cleared) {
		this.cleared.addAll(cleared);
	}

	public static TempleState get(ServerWorld world) {
		return world.getPersistentStateManager().getOrCreate(TYPE);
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
}
