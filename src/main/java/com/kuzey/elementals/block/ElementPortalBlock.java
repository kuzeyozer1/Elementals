package com.kuzey.elementals.block;

import com.kuzey.elementals.portal.PortalPlacer;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.Portal;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import net.minecraft.world.tick.ScheduledTickView;
import net.minecraft.entity.EntityCollisionHandler;
import net.minecraft.world.WorldView;

/** A Nether-style portal that links the Overworld with one of this mod's dimensions. */
public class ElementPortalBlock extends Block implements Portal {
	public static final EnumProperty<Direction.Axis> AXIS = Properties.HORIZONTAL_AXIS;
	private static final VoxelShape X_SHAPE = Block.createCuboidShape(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
	private static final VoxelShape Z_SHAPE = Block.createCuboidShape(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);

	private final RegistryKey<World> destination;
	private final Block frameBlock;

	public ElementPortalBlock(Settings settings, RegistryKey<World> destination, Block frameBlock) {
		super(settings);
		this.destination = destination;
		this.frameBlock = frameBlock;
		this.setDefaultState(this.stateManager.getDefaultState().with(AXIS, Direction.Axis.X));
	}

	@Override
	protected MapCodec<? extends Block> getCodec() {
		throw new UnsupportedOperationException("Portal blocks are not data-driven");
	}

	public Block getFrameBlock() {
		return frameBlock;
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
	}

	@Override
	protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return state.get(AXIS) == Direction.Axis.Z ? Z_SHAPE : X_SHAPE;
	}

	@Override
	protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction,
		BlockPos neighborPos, BlockState neighborState, Random random) {
		Direction.Axis axis = direction.getAxis();
		boolean inPlane = axis == Direction.Axis.Y || axis == state.get(AXIS);
		if (inPlane && !neighborState.isOf(this) && !neighborState.isOf(frameBlock)) {
			return Blocks.AIR.getDefaultState();
		}
		return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
	}

	@Override
	protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, EntityCollisionHandler handler, boolean bl) {
		if (entity.canUsePortals(false)) {
			entity.tryUsePortal(this, pos);
		}
	}

	@Override
	public int getPortalDelay(ServerWorld world, Entity entity) {
		if (entity instanceof PlayerEntity player) {
			return player.getAbilities().invulnerable ? 1 : 80;
		}
		return 0;
	}

	@Override
	public TeleportTarget createTeleportTarget(ServerWorld world, Entity entity, BlockPos pos) {
		RegistryKey<World> target = world.getRegistryKey() == destination ? World.OVERWORLD : destination;
		ServerWorld targetWorld = world.getServer().getWorld(target);
		if (targetWorld == null) {
			return null;
		}
		BlockPos arrival = PortalPlacer.findOrCreatePortal(targetWorld, entity.getBlockPos(), this, world.getBlockState(pos).get(AXIS));
		return new TeleportTarget(
			targetWorld,
			Vec3d.ofBottomCenter(arrival),
			Vec3d.ZERO,
			entity.getYaw(),
			entity.getPitch(),
			TeleportTarget.SEND_TRAVEL_THROUGH_PORTAL_PACKET.then(TeleportTarget.ADD_PORTAL_CHUNK_TICKET)
		);
	}

	@Override
	public Portal.Effect getPortalEffect() {
		return Portal.Effect.CONFUSION;
	}

	@Override
	public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
		if (random.nextInt(100) == 0) {
			world.playSoundClient(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLOCK_PORTAL_AMBIENT, SoundCategory.BLOCKS, 0.5F,
				random.nextFloat() * 0.4F + 0.8F, false);
		}
		for (int i = 0; i < 3; i++) {
			double x = pos.getX() + random.nextDouble();
			double y = pos.getY() + random.nextDouble();
			double z = pos.getZ() + random.nextDouble();
			world.addParticleClient(frameBlock == Blocks.OBSIDIAN ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CLOUD, x, y, z,
				(random.nextFloat() - 0.5) * 0.1, (random.nextFloat() - 0.5) * 0.1, (random.nextFloat() - 0.5) * 0.1);
		}
	}

	@Override
	protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
		return ItemStack.EMPTY;
	}

	@Override
	protected BlockState rotate(BlockState state, BlockRotation rotation) {
		return switch (rotation) {
			case COUNTERCLOCKWISE_90, CLOCKWISE_90 -> state.with(AXIS, state.get(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
			default -> state;
		};
	}
}
