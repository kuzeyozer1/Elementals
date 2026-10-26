package com.kuzey.eldoria.block;

import com.kuzey.eldoria.entity.ArchmageEntity;
import com.kuzey.eldoria.registry.ModBlocks;
import com.kuzey.eldoria.registry.ModEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ArcaneCoreBlockEntity extends BlockEntity {
	private static final double TRIGGER_RANGE = 10.0;

	public ArcaneCoreBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.ARCANE_CORE_ENTITY, pos, state);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, ArcaneCoreBlockEntity core) {
		if (world.getTime() % 10 != 0 || !(world instanceof ServerWorld serverWorld)) {
			return;
		}
		boolean playerNear = !serverWorld.getPlayers(p -> !p.isSpectator() && !p.isCreative()
			&& p.squaredDistanceTo(pos.toCenterPos()) < TRIGGER_RANGE * TRIGGER_RANGE).isEmpty();
		if (!playerNear) {
			return;
		}
		ArchmageEntity boss = ModEntities.ARCHMAGE.create(serverWorld, SpawnReason.STRUCTURE);
		if (boss == null) {
			return;
		}
		boss.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0.0F, 0.0F);
		boss.initialize(serverWorld, serverWorld.getLocalDifficulty(pos), SpawnReason.STRUCTURE, null);
		boss.setPersistent();
		boss.setHome(pos);
		serverWorld.spawnEntity(boss);
		serverWorld.playSound(null, pos, SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.HOSTILE, 2.0F, 0.6F);
		serverWorld.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.0F, 1.4F);
		// The Archmage only ever appears once: the core is gone after this.
		serverWorld.setBlockState(pos, Blocks.AIR.getDefaultState());
	}
}
