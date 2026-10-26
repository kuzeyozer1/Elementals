package com.kuzey.eldoria.block;

import com.kuzey.eldoria.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Sits at the top of a wizard tower and summons the Archmage once, when a player climbs up to it. */
public class ArcaneCoreBlock extends BlockWithEntity {
	public static final MapCodec<ArcaneCoreBlock> CODEC = createCodec(ArcaneCoreBlock::new);

	public ArcaneCoreBlock(Settings settings) {
		super(settings);
	}

	@Override
	protected MapCodec<? extends BlockWithEntity> getCodec() {
		return CODEC;
	}

	@Override
	protected BlockRenderType getRenderType(BlockState state) {
		return BlockRenderType.MODEL;
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new ArcaneCoreBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient() ? null : validateTicker(type, ModBlocks.ARCANE_CORE_ENTITY, ArcaneCoreBlockEntity::serverTick);
	}
}
