package com.kuzey.elementals.portal;

import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.block.ElementPortalBlock;
import com.kuzey.elementals.registry.ModBlocks;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.poi.PointOfInterest;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestType;

/** Finds a matching portal near the arrival point, or builds a new one. */
public final class PortalPlacer {
	private static final int SEARCH_RADIUS = 64;
	private static final RegistryKey<PointOfInterestType> AETHER_POI = RegistryKey.of(RegistryKeys.POINT_OF_INTEREST_TYPE, Elementals.id("aether_portal"));
	private static final RegistryKey<PointOfInterestType> LIGHTNING_POI = RegistryKey.of(RegistryKeys.POINT_OF_INTEREST_TYPE, Elementals.id("lightning_portal"));

	private PortalPlacer() {
	}

	public static BlockPos findOrCreatePortal(ServerWorld world, BlockPos near, ElementPortalBlock portal, Direction.Axis axis) {
		BlockPos center = BlockPos.ofFloored(world.getWorldBorder().clamp(near.getX(), near.getY(), near.getZ()));
		RegistryKey<PointOfInterestType> poiKey = portal == ModBlocks.AETHER_PORTAL ? AETHER_POI : LIGHTNING_POI;

		PointOfInterestStorage storage = world.getPointOfInterestStorage();
		storage.preloadChunks(world, center, SEARCH_RADIUS);
		Optional<BlockPos> existing = storage.getInSquare(type -> type.matchesKey(poiKey), center, SEARCH_RADIUS, PointOfInterestStorage.OccupationStatus.ANY)
			.map(PointOfInterest::getPos)
			.filter(pos -> world.getBlockState(pos).isOf(portal))
			.min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(center)));
		if (existing.isPresent()) {
			BlockPos pos = existing.get();
			while (world.getBlockState(pos.down()).isOf(portal)) {
				pos = pos.down();
			}
			return pos;
		}
		return buildPortal(world, center, portal, axis);
	}

	/** The arrival platform is built from the destination dimension's own stone. */
	private static BlockState platformBlock(ServerWorld world) {
		if (world.getRegistryKey() == ModBlocks.AETHER) {
			return ModBlocks.HOLYSTONE.getDefaultState();
		} else if (world.getRegistryKey() == ModBlocks.LIGHTNING_DIMENSION) {
			return ModBlocks.STORM_STONE.getDefaultState();
		}
		return Blocks.STONE.getDefaultState();
	}

	private static BlockPos buildPortal(ServerWorld world, BlockPos center, ElementPortalBlock portal, Direction.Axis axis) {
		world.getChunk(center);
		int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, center.getX(), center.getZ());
		if (y <= world.getBottomY() + 1) {
			// Nothing below (for example the Aether's void): build on a platform in the sky.
			y = 100;
		}
		y = MathHelper.clamp(y, world.getBottomY() + 2, world.getTopYInclusive() - 8);
		BlockPos base = new BlockPos(center.getX(), y, center.getZ());

		Direction along = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
		Direction across = axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
		BlockState frame = portal.getFrameBlock().getDefaultState();

		for (int a = -1; a <= 2; a++) {
			for (int c = -1; c <= 1; c++) {
				BlockPos floor = base.offset(along, a).offset(across, c).down();
				if (!world.getBlockState(floor).isSolidBlock(world, floor)) {
					world.setBlockState(floor, platformBlock(world));
				}
				for (int h = 0; h <= 3; h++) {
					world.setBlockState(base.offset(along, a).offset(across, c).up(h), Blocks.AIR.getDefaultState());
				}
			}
		}
		for (int h = -1; h <= 3; h++) {
			world.setBlockState(base.offset(along, -1).up(h), frame);
			world.setBlockState(base.offset(along, 2).up(h), frame);
		}
		for (int a = 0; a <= 1; a++) {
			world.setBlockState(base.offset(along, a).down(), frame);
			world.setBlockState(base.offset(along, a).up(3), frame);
		}
		BlockState portalState = portal.getDefaultState().with(ElementPortalBlock.AXIS, axis);
		for (int a = 0; a <= 1; a++) {
			for (int h = 0; h <= 2; h++) {
				world.setBlockState(base.offset(along, a).up(h), portalState, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
			}
		}
		return base;
	}
}
