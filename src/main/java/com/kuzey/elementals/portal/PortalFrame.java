package com.kuzey.elementals.portal;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldAccess;

/**
 * A rectangular portal frame (like a Nether portal frame) made of any block, found from a position inside it.
 * Based on the vanilla Nether portal shape rules: inside 2-21 wide and 3-21 tall.
 */
public class PortalFrame {
	private static final int MAX_SIZE = 21;

	private final WorldAccess world;
	private final Predicate<BlockState> frame;
	private final Direction.Axis axis;
	private final Direction negativeDir;
	private BlockPos lowerCorner;
	private int width;
	private int height;

	private PortalFrame(WorldAccess world, BlockPos pos, Direction.Axis axis, Predicate<BlockState> frame) {
		this.world = world;
		this.frame = frame;
		this.axis = axis;
		this.negativeDir = axis == Direction.Axis.X ? Direction.WEST : Direction.SOUTH;
		this.lowerCorner = findLowerCorner(pos);
		if (lowerCorner != null) {
			int w = getWidth(lowerCorner, negativeDir);
			this.width = w >= 2 && w <= MAX_SIZE ? w : 0;
			if (width > 0) {
				int h = getPotentialHeight();
				this.height = h >= 3 && h <= MAX_SIZE && isTopValid(h) ? h : 0;
			}
		}
	}

	/** Finds a complete frame around {@code pos} on either axis. */
	public static Optional<PortalFrame> find(WorldAccess world, BlockPos pos, Predicate<BlockState> frame) {
		PortalFrame x = new PortalFrame(world, pos, Direction.Axis.X, frame);
		if (x.isValid()) {
			return Optional.of(x);
		}
		PortalFrame z = new PortalFrame(world, pos, Direction.Axis.Z, frame);
		return z.isValid() ? Optional.of(z) : Optional.empty();
	}

	public boolean isValid() {
		return lowerCorner != null && width > 0 && height > 0;
	}

	public Direction.Axis getAxis() {
		return axis;
	}

	/** Whether {@code pos} is one of the frame blocks directly above the inside. */
	public boolean isTopFrameBlock(BlockPos pos) {
		for (int i = 0; i < width; i++) {
			if (lowerCorner.up(height).offset(negativeDir, i).equals(pos)) {
				return true;
			}
		}
		return false;
	}

	/** Fills the inside with the given portal block, replacing whatever portal was there. */
	public void fill(Block portal) {
		BlockState state = portal.getDefaultState().with(Properties.HORIZONTAL_AXIS, axis);
		BlockPos.iterate(lowerCorner, lowerCorner.offset(Direction.UP, height - 1).offset(negativeDir, width - 1))
			.forEach(pos -> world.setBlockState(pos, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE));
	}

	private static boolean validInside(BlockState state) {
		return state.isAir() || state.isIn(BlockTags.FIRE) || state.getBlock() instanceof NetherPortalBlock || state.getBlock() instanceof com.kuzey.elementals.block.ElementPortalBlock;
	}

	private BlockPos findLowerCorner(BlockPos pos) {
		int bottom = Math.max(world.getBottomY(), pos.getY() - MAX_SIZE);
		while (pos.getY() > bottom && validInside(world.getBlockState(pos.down()))) {
			pos = pos.down();
		}
		Direction direction = negativeDir.getOpposite();
		int j = getWidth(pos, direction) - 1;
		return j < 0 ? null : pos.offset(direction, j);
	}

	private int getWidth(BlockPos pos, Direction direction) {
		BlockPos.Mutable mutable = new BlockPos.Mutable();
		for (int i = 0; i <= MAX_SIZE; i++) {
			mutable.set(pos).move(direction, i);
			BlockState state = world.getBlockState(mutable);
			if (!validInside(state)) {
				return frame.test(state) ? i : 0;
			}
			if (!frame.test(world.getBlockState(mutable.move(Direction.DOWN)))) {
				break;
			}
		}
		return 0;
	}

	private int getPotentialHeight() {
		BlockPos.Mutable pos = new BlockPos.Mutable();
		for (int i = 0; i < MAX_SIZE; i++) {
			pos.set(lowerCorner).move(Direction.UP, i).move(negativeDir, -1);
			if (!frame.test(world.getBlockState(pos))) {
				return i;
			}
			pos.set(lowerCorner).move(Direction.UP, i).move(negativeDir, width);
			if (!frame.test(world.getBlockState(pos))) {
				return i;
			}
			for (int j = 0; j < width; j++) {
				pos.set(lowerCorner).move(Direction.UP, i).move(negativeDir, j);
				if (!validInside(world.getBlockState(pos))) {
					return i;
				}
			}
		}
		return MAX_SIZE;
	}

	private boolean isTopValid(int h) {
		BlockPos.Mutable pos = new BlockPos.Mutable();
		for (int i = 0; i < width; i++) {
			pos.set(lowerCorner).move(Direction.UP, h).move(negativeDir, i);
			if (!frame.test(world.getBlockState(pos))) {
				return false;
			}
		}
		return true;
	}

	public static boolean isObsidian(BlockState state) {
		return state.isOf(Blocks.OBSIDIAN);
	}
}
