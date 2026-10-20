package com.kuzey.elementals.registry;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.block.ElementPortalBlock;
import com.kuzey.elementals.block.TempleCoreBlock;
import com.kuzey.elementals.block.TempleCoreBlockEntity;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.DryVegetationBlock;
import net.minecraft.block.FlowerBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.TintedParticleLeavesBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Rarity;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestType;

public final class ModBlocks {
	public static final RegistryKey<World> AETHER = RegistryKey.of(RegistryKeys.WORLD, Elementals.id("aether"));
	public static final RegistryKey<World> LIGHTNING_DIMENSION = RegistryKey.of(RegistryKeys.WORLD, Elementals.id("lightning_dimension"));

	public static final Block ELEMENTAL_ORE = register("elemental_ore", Block::new, AbstractBlock.Settings.copy(Blocks.DIAMOND_ORE), new Item.Settings());

	public static final Block FIRE_BLOCK = register("fire_block", Block::new, elementSettings(MapColor.RED, 0), new Item.Settings().rarity(Rarity.RARE).fireproof());
	public static final Block WIND_BLOCK = register("wind_block", Block::new, elementSettings(MapColor.WHITE, 0), new Item.Settings().rarity(Rarity.RARE));
	public static final Block WATER_BLOCK = register("water_block", Block::new, elementSettings(MapColor.BLUE, 0), new Item.Settings().rarity(Rarity.RARE));
	public static final Block LIGHTNING_BLOCK = register("lightning_block", Block::new, elementSettings(MapColor.YELLOW, 7), new Item.Settings().rarity(Rarity.RARE));
	public static final Block EARTH_BLOCK = register("earth_block", Block::new, elementSettings(MapColor.GREEN, 0), new Item.Settings().rarity(Rarity.RARE));

	// Aether blocks
	public static final Block AETHER_GRASS = register("aether_grass", Block::new, AbstractBlock.Settings.copy(Blocks.GRASS_BLOCK).mapColor(MapColor.LIGHT_BLUE), new Item.Settings());
	public static final Block AETHER_DIRT = register("aether_dirt", Block::new, AbstractBlock.Settings.copy(Blocks.DIRT).mapColor(MapColor.OFF_WHITE), new Item.Settings());
	public static final Block HOLYSTONE = register("holystone", Block::new, stoneSettings(MapColor.OFF_WHITE, 0), new Item.Settings());
	public static final Block POLISHED_HOLYSTONE = register("polished_holystone", Block::new, stoneSettings(MapColor.OFF_WHITE, 0), new Item.Settings());
	public static final Block HOLYSTONE_BRICKS = register("holystone_bricks", Block::new, stoneSettings(MapColor.OFF_WHITE, 0), new Item.Settings());
	public static final Block SKYROOT_LOG = register("skyroot_log", PillarBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_LOG).mapColor(MapColor.PALE_YELLOW), new Item.Settings());
	public static final Block SKYROOT_PLANKS = register("skyroot_planks", Block::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).mapColor(MapColor.PALE_YELLOW), new Item.Settings());
	public static final Block SKYROOT_LEAVES = register("skyroot_leaves", settings -> new TintedParticleLeavesBlock(0.01F, settings),
		AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).mapColor(MapColor.LIGHT_BLUE), new Item.Settings());
	public static final Block SKY_CRYSTAL = register("sky_crystal", Block::new, AbstractBlock.Settings.copy(Blocks.AMETHYST_BLOCK).mapColor(MapColor.LIGHT_BLUE).luminance(state -> 12), new Item.Settings());
	public static final Block SKY_GLASS = register("sky_glass", TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS), new Item.Settings());
	public static final Block SKYBLOOM = register("skybloom", settings -> new FlowerBlock(StatusEffects.SLOW_FALLING, 5.0F, settings),
		AbstractBlock.Settings.copy(Blocks.DANDELION), new Item.Settings());

	// Lightning Dimension blocks
	public static final Block STORM_SOIL = register("storm_soil", Block::new, AbstractBlock.Settings.copy(Blocks.COARSE_DIRT).mapColor(MapColor.GRAY), new Item.Settings());
	public static final Block STORM_DIRT = register("storm_dirt", Block::new, AbstractBlock.Settings.copy(Blocks.DIRT).mapColor(MapColor.GRAY), new Item.Settings());
	public static final Block STORM_STONE = register("storm_stone", Block::new, stoneSettings(MapColor.DEEPSLATE_GRAY, 0), new Item.Settings());
	public static final Block POLISHED_STORM_STONE = register("polished_storm_stone", Block::new, stoneSettings(MapColor.DEEPSLATE_GRAY, 0), new Item.Settings());
	public static final Block STORM_STONE_BRICKS = register("storm_stone_bricks", Block::new, stoneSettings(MapColor.DEEPSLATE_GRAY, 0), new Item.Settings());
	public static final Block CHARGED_STONE = register("charged_stone", Block::new, stoneSettings(MapColor.YELLOW, 9), new Item.Settings());
	public static final Block STORM_SAND = register("storm_sand", Block::new, AbstractBlock.Settings.copy(Blocks.SAND).mapColor(MapColor.GRAY), new Item.Settings());
	public static final Block FULGURITE_GLASS = register("fulgurite_glass", TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS).mapColor(MapColor.YELLOW), new Item.Settings());
	public static final Block STORM_SHRUB = register("storm_shrub", DryVegetationBlock::new, AbstractBlock.Settings.copy(Blocks.DEAD_BUSH), new Item.Settings());

	public static final Block AETHER_PORTAL = registerNoItem("aether_portal",
		settings -> new ElementPortalBlock(settings, AETHER, Blocks.GLOWSTONE), portalSettings(MapColor.LIGHT_BLUE));
	public static final Block LIGHTNING_PORTAL = registerNoItem("lightning_portal",
		settings -> new ElementPortalBlock(settings, LIGHTNING_DIMENSION, Blocks.OBSIDIAN), portalSettings(MapColor.YELLOW));

	public static final Block TEMPLE_CORE = registerNoItem("temple_core", TempleCoreBlock::new,
		AbstractBlock.Settings.create().strength(-1.0F, 3600000.0F).dropsNothing().luminance(state -> 12).pistonBehavior(PistonBehavior.BLOCK));

	public static final BlockEntityType<TempleCoreBlockEntity> TEMPLE_CORE_ENTITY = Registry.register(
		Registries.BLOCK_ENTITY_TYPE,
		Elementals.id("temple_core"),
		FabricBlockEntityTypeBuilder.create(TempleCoreBlockEntity::new, TEMPLE_CORE).build()
	);

	public static final PointOfInterestType AETHER_PORTAL_POI = PointOfInterestHelper.register(Elementals.id("aether_portal"), 0, 1, AETHER_PORTAL);
	public static final PointOfInterestType LIGHTNING_PORTAL_POI = PointOfInterestHelper.register(Elementals.id("lightning_portal"), 0, 1, LIGHTNING_PORTAL);

	private static final Map<Element, Block> ELEMENT_BLOCKS = new EnumMap<>(Map.of(
		Element.FIRE, FIRE_BLOCK,
		Element.WIND, WIND_BLOCK,
		Element.WATER, WATER_BLOCK,
		Element.LIGHTNING, LIGHTNING_BLOCK,
		Element.EARTH, EARTH_BLOCK
	));

	private ModBlocks() {
	}

	public static Block elementBlock(Element element) {
		return ELEMENT_BLOCKS.get(element);
	}

	private static AbstractBlock.Settings elementSettings(MapColor color, int light) {
		return AbstractBlock.Settings.create().mapColor(color).requiresTool().strength(5.0F, 6.0F).sounds(BlockSoundGroup.METAL).luminance(state -> light);
	}

	private static AbstractBlock.Settings stoneSettings(MapColor color, int light) {
		return AbstractBlock.Settings.copy(Blocks.STONE).mapColor(color).luminance(state -> light);
	}

	private static AbstractBlock.Settings portalSettings(MapColor color) {
		return AbstractBlock.Settings.create()
			.mapColor(color)
			.noCollision()
			.strength(-1.0F)
			.sounds(BlockSoundGroup.GLASS)
			.luminance(state -> 11)
			.pistonBehavior(PistonBehavior.BLOCK)
			.dropsNothing();
	}

	private static Block register(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings, Item.Settings itemSettings) {
		Block block = registerNoItem(name, factory, settings);
		RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, Elementals.id(name));
		Registry.register(Registries.ITEM, itemKey, new BlockItem(block, itemSettings.registryKey(itemKey).useBlockPrefixedTranslationKey()));
		return block;
	}

	private static Block registerNoItem(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
		RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, Elementals.id(name));
		return Registry.register(Registries.BLOCK, key, factory.apply(settings.registryKey(key)));
	}

	public static void register() {
		FlammableBlockRegistry.getDefaultInstance().add(SKYROOT_LOG, 5, 5);
		FlammableBlockRegistry.getDefaultInstance().add(SKYROOT_PLANKS, 5, 20);
		FlammableBlockRegistry.getDefaultInstance().add(SKYROOT_LEAVES, 30, 60);
	}
}
