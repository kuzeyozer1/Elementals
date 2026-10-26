package com.kuzey.eldoria.registry;

import com.kuzey.eldoria.Eldoria;
import com.kuzey.eldoria.entity.ArchmageEntity;
import com.kuzey.eldoria.entity.CrystalGolemEntity;
import com.kuzey.eldoria.entity.EmberImpEntity;
import com.kuzey.eldoria.entity.FrostWraithEntity;
import com.kuzey.eldoria.entity.MossbackEntity;
import com.kuzey.eldoria.entity.ShadeEntity;
import com.kuzey.eldoria.entity.SpellProjectileEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.Heightmap;

public final class ModEntities {
	public static final EntityType<SpellProjectileEntity> SPELL_PROJECTILE = register("spell_projectile",
		EntityType.Builder.<SpellProjectileEntity>create(SpellProjectileEntity::new, SpawnGroup.MISC).dimensions(0.4F, 0.4F).maxTrackingRange(8).trackingTickInterval(2));

	public static final EntityType<CrystalGolemEntity> CRYSTAL_GOLEM = register("crystal_golem",
		EntityType.Builder.create(CrystalGolemEntity::new, SpawnGroup.CREATURE).dimensions(1.4F, 2.7F).maxTrackingRange(10));
	public static final EntityType<ShadeEntity> SHADE = register("shade",
		EntityType.Builder.create(ShadeEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 2.9F).eyeHeight(2.55F).maxTrackingRange(8).notAllowedInPeaceful());
	public static final EntityType<MossbackEntity> MOSSBACK = register("mossback",
		EntityType.Builder.create(MossbackEntity::new, SpawnGroup.CREATURE).dimensions(0.9F, 1.4F).eyeHeight(1.3F).maxTrackingRange(10));
	public static final EntityType<EmberImpEntity> EMBER_IMP = register("ember_imp",
		EntityType.Builder.create(EmberImpEntity::new, SpawnGroup.MONSTER).makeFireImmune().dimensions(0.45F, 1.3F).maxTrackingRange(8).notAllowedInPeaceful());
	public static final EntityType<FrostWraithEntity> FROST_WRAITH = register("frost_wraith",
		EntityType.Builder.create(FrostWraithEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.99F).eyeHeight(1.74F).maxTrackingRange(8).notAllowedInPeaceful());
	public static final EntityType<ArchmageEntity> ARCHMAGE = register("archmage",
		EntityType.Builder.create(ArchmageEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.95F).maxTrackingRange(10).notAllowedInPeaceful());

	private ModEntities() {
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, Eldoria.id(name));
		return Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(CRYSTAL_GOLEM, CrystalGolemEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SHADE, ShadeEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(MOSSBACK, CowEntity.createCowAttributes());
		FabricDefaultAttributeRegistry.register(EMBER_IMP, EmberImpEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(FROST_WRAITH, FrostWraithEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ARCHMAGE, ArchmageEntity.createAttributes());

		SpawnRestriction.register(CRYSTAL_GOLEM, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MobEntity::canMobSpawn);
		SpawnRestriction.register(SHADE, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
		SpawnRestriction.register(MOSSBACK, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);
		SpawnRestriction.register(EMBER_IMP, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnIgnoreLightLevel);
		SpawnRestriction.register(FROST_WRAITH, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
	}
}
