package com.kuzey.elementals.entity.mob;

import com.kuzey.elementals.registry.ModEntities;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.DyeColor;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** A fluffy white Aether sheep. */
public class CloudSheepEntity extends SheepEntity {
	public CloudSheepEntity(EntityType<? extends SheepEntity> type, World world) {
		super(type, world);
	}

	@Override
	public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
		EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
		this.setColor(DyeColor.WHITE);
		return data;
	}

	@Nullable
	@Override
	public SheepEntity createChild(ServerWorld world, PassiveEntity entity) {
		return ModEntities.CLOUD_SHEEP.create(world, SpawnReason.BREEDING);
	}
}
