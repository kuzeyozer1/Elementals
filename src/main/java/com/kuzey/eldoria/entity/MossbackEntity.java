package com.kuzey.eldoria.entity;

import com.kuzey.eldoria.registry.ModEntities;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

/** A gentle, moss-covered grazer of the glowing jungles. It can be milked and bred like a cow. */
public class MossbackEntity extends CowEntity {
	public MossbackEntity(EntityType<? extends CowEntity> type, World world) {
		super(type, world);
	}

	@Override
	public CowEntity createChild(ServerWorld world, PassiveEntity entity) {
		return ModEntities.MOSSBACK.create(world, SpawnReason.BREEDING);
	}
}
