package com.kuzey.elementals.block;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.Block;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Sits in the middle of a temple and summons the temple's boss once, when a player comes close. */
public class TempleCoreBlock extends BlockWithEntity {
	public static final EnumProperty<Element> ELEMENT = EnumProperty.of("element", Element.class);
	public static final MapCodec<TempleCoreBlock> CODEC = createCodec(TempleCoreBlock::new);

	public TempleCoreBlock(Settings settings) {
		super(settings);
		this.setDefaultState(this.stateManager.getDefaultState().with(ELEMENT, Element.FIRE));
	}

	@Override
	protected MapCodec<? extends BlockWithEntity> getCodec() {
		return CODEC;
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(ELEMENT);
	}

	@Override
	protected BlockRenderType getRenderType(BlockState state) {
		return BlockRenderType.MODEL;
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new TempleCoreBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient() ? null : validateTicker(type, ModBlocks.TEMPLE_CORE_ENTITY, TempleCoreBlockEntity::serverTick);
	}
}
