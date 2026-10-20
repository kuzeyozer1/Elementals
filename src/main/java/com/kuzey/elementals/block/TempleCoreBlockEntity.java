package com.kuzey.elementals.block;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.entity.boss.ElementBoss;
import com.kuzey.elementals.registry.ModBlocks;
import com.kuzey.elementals.registry.ModEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class TempleCoreBlockEntity extends BlockEntity {
	private static final double TRIGGER_RANGE = 12.0;

	public TempleCoreBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.TEMPLE_CORE_ENTITY, pos, state);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, TempleCoreBlockEntity core) {
		if (world.getTime() % 10 != 0 || !(world instanceof ServerWorld serverWorld)) {
			return;
		}
		boolean playerNear = !serverWorld.getPlayers(p -> !p.isSpectator() && p.squaredDistanceTo(pos.toCenterPos()) < TRIGGER_RANGE * TRIGGER_RANGE).isEmpty();
		if (!playerNear) {
			return;
		}

		Element element = state.get(TempleCoreBlock.ELEMENT);
		EntityType<? extends MobEntity> type = ModEntities.bossFor(element);
		MobEntity boss = type.create(serverWorld, SpawnReason.STRUCTURE);
		if (boss == null) {
			return;
		}
		boss.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0.0F, 0.0F);
		boss.initialize(serverWorld, serverWorld.getLocalDifficulty(pos), SpawnReason.STRUCTURE, null);
		boss.setPersistent();
		if (boss instanceof ElementBoss elementBoss) {
			elementBoss.getBossSupport().setTemple(pos);
		}
		serverWorld.spawnEntity(boss);
		serverWorld.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.0F, 1.0F);

		// The boss only ever spawns once: the core is gone after this.
		boolean underwater = serverWorld.getFluidState(pos.up()).isOf(Fluids.WATER);
		serverWorld.setBlockState(pos, underwater ? Blocks.WATER.getDefaultState() : Blocks.AIR.getDefaultState());
	}
}
