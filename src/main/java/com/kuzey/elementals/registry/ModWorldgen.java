package com.kuzey.elementals.registry;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.world.ElementTemplePiece;
import com.kuzey.elementals.world.ElementTempleStructure;
import com.kuzey.elementals.world.SpireFeature;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

public final class ModWorldgen {
	public static final StructureType<ElementTempleStructure> ELEMENT_TEMPLE = Registry.register(
		Registries.STRUCTURE_TYPE, Elementals.id("element_temple"), () -> ElementTempleStructure.CODEC);
	public static final StructurePieceType ELEMENT_TEMPLE_PIECE = Registry.register(
		Registries.STRUCTURE_PIECE, Elementals.id("element_temple"), (StructurePieceType.Simple) ElementTemplePiece::new);
	public static final Feature<DefaultFeatureConfig> SPIRE = Registry.register(
		Registries.FEATURE, Elementals.id("spire"), new SpireFeature(DefaultFeatureConfig.CODEC));

	private static final RegistryKey<PlacedFeature> OVERWORLD_ELEMENTAL_ORE = RegistryKey.of(RegistryKeys.PLACED_FEATURE, Elementals.id("ore_elemental"));

	private ModWorldgen() {
	}

	public static RegistryKey<Structure> templeKey(Element element) {
		return RegistryKey.of(RegistryKeys.STRUCTURE, Elementals.id(element.id() + "_temple"));
	}

	public static void register() {
		// The Aether and Lightning Dimension biomes list their ores directly; the Overworld gets them here.
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Feature.UNDERGROUND_ORES, OVERWORLD_ELEMENTAL_ORE);
	}
}
