package com.kuzey.elementals.registry;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.entity.boss.EarthBossEntity;
import com.kuzey.elementals.entity.boss.FireBossEntity;
import com.kuzey.elementals.entity.boss.LightningBossEntity;
import com.kuzey.elementals.entity.boss.WaterBossEntity;
import com.kuzey.elementals.entity.boss.WindBossEntity;
import com.kuzey.elementals.entity.mob.CloudSheepEntity;
import com.kuzey.elementals.entity.mob.SkyGliderEntity;
import com.kuzey.elementals.entity.mob.SparkEntity;
import com.kuzey.elementals.entity.mob.StormGolemEntity;
import com.kuzey.elementals.entity.mob.StormWispEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.ParrotEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;

public final class ModEntities {
	public static final EntityType<CloudSheepEntity> CLOUD_SHEEP = register("cloud_sheep",
		EntityType.Builder.create(CloudSheepEntity::new, SpawnGroup.CREATURE).dimensions(0.9F, 1.3F).eyeHeight(1.235F).maxTrackingRange(10));
	public static final EntityType<SkyGliderEntity> SKY_GLIDER = register("sky_glider",
		EntityType.Builder.create(SkyGliderEntity::new, SpawnGroup.CREATURE).dimensions(0.5F, 0.9F).eyeHeight(0.54F).maxTrackingRange(8));
	public static final EntityType<StormWispEntity> STORM_WISP = register("storm_wisp",
		EntityType.Builder.create(StormWispEntity::new, SpawnGroup.MONSTER).makeFireImmune().dimensions(0.6F, 1.8F).maxTrackingRange(8).notAllowedInPeaceful());
	public static final EntityType<SparkEntity> SPARK = register("spark",
		EntityType.Builder.create(SparkEntity::new, SpawnGroup.MONSTER).dimensions(0.4F, 0.3F).eyeHeight(0.13F).maxTrackingRange(8).notAllowedInPeaceful());
	public static final EntityType<StormGolemEntity> STORM_GOLEM = register("storm_golem",
		EntityType.Builder.create(StormGolemEntity::new, SpawnGroup.MONSTER).dimensions(1.4F, 2.7F).maxTrackingRange(10).notAllowedInPeaceful());

	public static final EntityType<FireBossEntity> FIRE_BOSS = register("fire_boss",
		EntityType.Builder.create(FireBossEntity::new, SpawnGroup.MONSTER).makeFireImmune().dimensions(0.6F, 1.8F).maxTrackingRange(10).notAllowedInPeaceful());
	public static final EntityType<WindBossEntity> WIND_BOSS = register("wind_boss",
		EntityType.Builder.create(WindBossEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.77F).eyeHeight(1.3452F).maxTrackingRange(10).notAllowedInPeaceful());
	public static final EntityType<WaterBossEntity> WATER_BOSS = register("water_boss",
		EntityType.Builder.create(WaterBossEntity::new, SpawnGroup.MONSTER).dimensions(1.9975F, 1.9975F).eyeHeight(0.99875F).maxTrackingRange(10).notAllowedInPeaceful());
	public static final EntityType<LightningBossEntity> LIGHTNING_BOSS = register("lightning_boss",
		EntityType.Builder.create(LightningBossEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.95F).maxTrackingRange(10).notAllowedInPeaceful());
	public static final EntityType<EarthBossEntity> EARTH_BOSS = register("earth_boss",
		EntityType.Builder.create(EarthBossEntity::new, SpawnGroup.MONSTER).dimensions(1.95F, 2.2F).maxTrackingRange(10).notAllowedInPeaceful());

	private ModEntities() {
	}

	public static EntityType<? extends MobEntity> bossFor(Element element) {
		return switch (element) {
			case FIRE -> FIRE_BOSS;
			case WIND -> WIND_BOSS;
			case WATER -> WATER_BOSS;
			case LIGHTNING -> LIGHTNING_BOSS;
			case EARTH -> EARTH_BOSS;
		};
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, Elementals.id(name));
		return Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
	}

	private static <T extends MobEntity> boolean canHostileSpawn(EntityType<T> type, ServerWorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
		return world.getDifficulty() != Difficulty.PEACEFUL && MobEntity.canMobSpawn(type, world, reason, pos, random);
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(CLOUD_SHEEP, SheepEntity.createSheepAttributes());
		FabricDefaultAttributeRegistry.register(SKY_GLIDER, ParrotEntity.createParrotAttributes());
		FabricDefaultAttributeRegistry.register(STORM_WISP, StormWispEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SPARK, SparkEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(STORM_GOLEM, StormGolemEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(FIRE_BOSS, FireBossEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(WIND_BOSS, WindBossEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(WATER_BOSS, WaterBossEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(LIGHTNING_BOSS, LightningBossEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(EARTH_BOSS, EarthBossEntity.createAttributes());

		SpawnRestriction.register(CLOUD_SHEEP, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);
		SpawnRestriction.register(SKY_GLIDER, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING,
			(type, world, reason, pos, random) -> world.getBlockState(pos.down()).isIn(BlockTags.PARROTS_SPAWNABLE_ON));
		SpawnRestriction.register(STORM_WISP, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canHostileSpawn);
		SpawnRestriction.register(SPARK, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canHostileSpawn);
		SpawnRestriction.register(STORM_GOLEM, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canHostileSpawn);
	}
}
