package com.kuzey.eldoria.registry;

import com.kuzey.eldoria.Eldoria;
import com.kuzey.eldoria.world.CrystalSpikeFeature;
import com.kuzey.eldoria.world.GiantGlowcapFeature;
import com.kuzey.eldoria.world.WizardTowerPiece;
import com.kuzey.eldoria.world.WizardTowerStructure;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.structure.StructureType;

public final class ModWorldgen {
	public static final Feature<DefaultFeatureConfig> GIANT_GLOWCAP = Registry.register(
		Registries.FEATURE, Eldoria.id("giant_glowcap"), new GiantGlowcapFeature(DefaultFeatureConfig.CODEC));
	public static final Feature<DefaultFeatureConfig> MANA_SPIKE = Registry.register(
		Registries.FEATURE, Eldoria.id("mana_spike"), new CrystalSpikeFeature(DefaultFeatureConfig.CODEC, ModBlocks.MANA_CRYSTAL_BLOCK::getDefaultState, 22));
	public static final Feature<DefaultFeatureConfig> FROST_SPIKE = Registry.register(
		Registries.FEATURE, Eldoria.id("frost_spike"), new CrystalSpikeFeature(DefaultFeatureConfig.CODEC, ModBlocks.FROST_CRYSTAL::getDefaultState, 18));

	public static final StructureType<WizardTowerStructure> WIZARD_TOWER = Registry.register(
		Registries.STRUCTURE_TYPE, Eldoria.id("wizard_tower"), () -> WizardTowerStructure.CODEC);
	public static final StructurePieceType WIZARD_TOWER_PIECE = Registry.register(
		Registries.STRUCTURE_PIECE, Eldoria.id("wizard_tower"), WizardTowerPiece::new);

	private ModWorldgen() {
	}

	public static void register() {
	}
}
