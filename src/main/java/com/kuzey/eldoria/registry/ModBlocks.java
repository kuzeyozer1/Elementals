package com.kuzey.eldoria.registry;

import com.kuzey.eldoria.Eldoria;
import com.kuzey.eldoria.block.ArcaneCoreBlock;
import com.kuzey.eldoria.block.ArcaneCoreBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FlowerBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.MushroomBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.block.ShortPlantBlock;
import net.minecraft.block.TintedParticleLeavesBlock;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Rarity;
import net.minecraft.world.gen.feature.ConfiguredFeature;

public final class ModBlocks {
	/** Every block with an item, in creative tab order. */
	public static final List<Block> WITH_ITEMS = new ArrayList<>();

	// Stone: duskstone replaces stone everywhere in Eldoria, abyssal slate replaces deepslate.
	public static final Block DUSKSTONE = register("duskstone", Block::new, stone(MapColor.PURPLE, 1.5F));
	public static final Block POLISHED_DUSKSTONE = register("polished_duskstone", Block::new, stone(MapColor.PURPLE, 1.5F));
	public static final Block DUSKSTONE_BRICKS = register("duskstone_bricks", Block::new, stone(MapColor.PURPLE, 1.5F));
	public static final Block CHISELED_DUSKSTONE = register("chiseled_duskstone", Block::new, stone(MapColor.PURPLE, 1.5F).luminance(s -> 6));
	public static final Block ABYSSAL_SLATE = register("abyssal_slate", Block::new, stone(MapColor.BLACK, 3.0F).sounds(BlockSoundGroup.DEEPSLATE));
	public static final Block ABYSSAL_SLATE_BRICKS = register("abyssal_slate_bricks", Block::new, stone(MapColor.BLACK, 3.0F).sounds(BlockSoundGroup.DEEPSLATE_BRICKS));

	// Soils and surfaces
	public static final Block LUMEN_GRASS = register("lumen_grass", Block::new, AbstractBlock.Settings.copy(Blocks.GRASS_BLOCK).mapColor(MapColor.CYAN).luminance(s -> 3));
	public static final Block DUSK_SOIL = register("dusk_soil", Block::new, AbstractBlock.Settings.copy(Blocks.DIRT).mapColor(MapColor.BROWN));
	public static final Block TWILIGHT_MOSS = register("twilight_moss", Block::new, AbstractBlock.Settings.copy(Blocks.MOSS_BLOCK).mapColor(MapColor.MAGENTA));
	public static final Block AMBER_SAND = register("amber_sand", Block::new, AbstractBlock.Settings.copy(Blocks.SAND).mapColor(MapColor.ORANGE));
	public static final Block PEARL_SAND = register("pearl_sand", Block::new, AbstractBlock.Settings.copy(Blocks.SAND).mapColor(MapColor.WHITE_GRAY));
	public static final Block ASH_BLOCK = register("ash_block", Block::new, AbstractBlock.Settings.copy(Blocks.COARSE_DIRT).mapColor(MapColor.GRAY));
	public static final Block EMBER_ROCK = register("ember_rock", Block::new, stone(MapColor.DARK_RED, 1.5F).luminance(s -> 7));
	public static final Block RIMESTONE = register("rimestone", Block::new, stone(MapColor.LIGHT_BLUE, 1.2F).slipperiness(0.9F));
	public static final Block FROST_CRYSTAL = register("frost_crystal", Block::new,
		AbstractBlock.Settings.copy(Blocks.AMETHYST_BLOCK).mapColor(MapColor.LIGHT_BLUE).luminance(s -> 9));
	public static final Block MANA_CRYSTAL_BLOCK = register("mana_crystal_block", Block::new,
		AbstractBlock.Settings.copy(Blocks.AMETHYST_BLOCK).mapColor(MapColor.CYAN).luminance(s -> 12));

	// Woods
	public static final Block SILVERWOOD_LOG = register("silverwood_log", PillarBlock::new, log(MapColor.WHITE_GRAY));
	public static final Block SILVERWOOD_PLANKS = register("silverwood_planks", Block::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).mapColor(MapColor.WHITE_GRAY));
	public static final Block SILVERWOOD_LEAVES = register("silverwood_leaves", s -> new TintedParticleLeavesBlock(0.01F, s), leaves(MapColor.CYAN, 4));
	public static final Block DUSKWOOD_LOG = register("duskwood_log", PillarBlock::new, log(MapColor.PURPLE));
	public static final Block DUSKWOOD_PLANKS = register("duskwood_planks", Block::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).mapColor(MapColor.PURPLE));
	public static final Block DUSKWOOD_LEAVES = register("duskwood_leaves", s -> new TintedParticleLeavesBlock(0.01F, s), leaves(MapColor.MAGENTA, 3));
	public static final Block SUNWOOD_LOG = register("sunwood_log", PillarBlock::new, log(MapColor.ORANGE));
	public static final Block SUNWOOD_PLANKS = register("sunwood_planks", Block::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).mapColor(MapColor.ORANGE));
	public static final Block SUNWOOD_LEAVES = register("sunwood_leaves", s -> new TintedParticleLeavesBlock(0.01F, s), leaves(MapColor.YELLOW, 4));
	public static final Block SILVERWOOD_SAPLING = sapling("silverwood");
	public static final Block DUSKWOOD_SAPLING = sapling("duskwood");
	public static final Block SUNWOOD_SAPLING = sapling("sunwood");

	// Giant glowing mushrooms
	public static final Block GLOWCAP_STEM = register("glowcap_stem", MushroomBlock::new, AbstractBlock.Settings.copy(Blocks.MUSHROOM_STEM).luminance(s -> 6));
	public static final Block BLUE_GLOWCAP = register("blue_glowcap", MushroomBlock::new,
		AbstractBlock.Settings.copy(Blocks.RED_MUSHROOM_BLOCK).mapColor(MapColor.BLUE).luminance(s -> 14));
	public static final Block PINK_GLOWCAP = register("pink_glowcap", MushroomBlock::new,
		AbstractBlock.Settings.copy(Blocks.RED_MUSHROOM_BLOCK).mapColor(MapColor.PINK).luminance(s -> 14));

	// Plants
	public static final Block STARBLOOM = register("starbloom", s -> new FlowerBlock(StatusEffects.NIGHT_VISION, 8.0F, s), flower(7));
	public static final Block MOONPETAL = register("moonpetal", s -> new FlowerBlock(StatusEffects.SLOW_FALLING, 5.0F, s), flower(5));
	public static final Block EMBERLILY = register("emberlily", s -> new FlowerBlock(StatusEffects.FIRE_RESISTANCE, 6.0F, s), flower(9));
	public static final Block FROSTBELL = register("frostbell", s -> new FlowerBlock(StatusEffects.RESISTANCE, 4.0F, s), flower(6));
	public static final Block GLOWCAP = register("glowcap", s -> new FlowerBlock(StatusEffects.GLOWING, 6.0F, s), flower(10));
	public static final Block WHISPERFERN = register("whisperfern", ShortPlantBlock::new, AbstractBlock.Settings.copy(Blocks.FERN).luminance(s -> 2));
	public static final Block MANA_BLOSSOM = register("mana_blossom", s -> new FlowerBlock(StatusEffects.REGENERATION, 4.0F, s), flower(11));

	// Ores
	public static final Block MANA_CRYSTAL_ORE = register("mana_crystal_ore", Block::new, stone(MapColor.PURPLE, 3.0F).luminance(s -> 6).requiresTool());
	public static final Block MITHRIL_ORE = register("mithril_ore", Block::new, stone(MapColor.PURPLE, 3.0F).requiresTool());
	public static final Block SUNSTONE_ORE = register("sunstone_ore", Block::new, stone(MapColor.PURPLE, 3.0F).luminance(s -> 10).requiresTool());
	public static final Block MITHRIL_BLOCK = register("mithril_block", Block::new,
		AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).mapColor(MapColor.LIGHT_BLUE).sounds(BlockSoundGroup.NETHERITE));

	// The heart of a wizard tower: summons the Archmage when a player comes near.
	public static final Block ARCANE_CORE = registerNoItem("arcane_core", ArcaneCoreBlock::new,
		AbstractBlock.Settings.copy(Blocks.BEDROCK).luminance(s -> 15).mapColor(MapColor.PURPLE));
	public static final BlockEntityType<ArcaneCoreBlockEntity> ARCANE_CORE_ENTITY = Registry.register(
		Registries.BLOCK_ENTITY_TYPE, Eldoria.id("arcane_core"),
		FabricBlockEntityTypeBuilder.create(ArcaneCoreBlockEntity::new, ARCANE_CORE).build());

	private ModBlocks() {
	}

	private static AbstractBlock.Settings stone(MapColor color, float hardness) {
		return AbstractBlock.Settings.copy(Blocks.STONE).mapColor(color).strength(hardness, 6.0F).requiresTool();
	}

	private static AbstractBlock.Settings log(MapColor color) {
		return AbstractBlock.Settings.copy(Blocks.OAK_LOG).mapColor(color);
	}

	private static AbstractBlock.Settings leaves(MapColor color, int light) {
		return AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).mapColor(color).luminance(s -> light);
	}

	private static AbstractBlock.Settings flower(int light) {
		return AbstractBlock.Settings.copy(Blocks.POPPY).luminance(s -> light);
	}

	private static Block sapling(String wood) {
		RegistryKey<ConfiguredFeature<?, ?>> tree = RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, Eldoria.id(wood + "_tree"));
		SaplingGenerator generator = new SaplingGenerator(Eldoria.MOD_ID + "_" + wood, Optional.empty(), Optional.of(tree), Optional.empty());
		return register(wood + "_sapling", s -> new SaplingBlock(generator, s), AbstractBlock.Settings.copy(Blocks.OAK_SAPLING));
	}

	private static Block register(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
		Block block = registerNoItem(name, factory, settings);
		RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, Eldoria.id(name));
		Registry.register(Registries.ITEM, itemKey, new BlockItem(block, new Item.Settings().registryKey(itemKey).useBlockPrefixedTranslationKey()));
		WITH_ITEMS.add(block);
		return block;
	}

	private static Block registerNoItem(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
		RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, Eldoria.id(name));
		return Registry.register(Registries.BLOCK, key, factory.apply(settings.registryKey(key)));
	}

	public static void register() {
	}
}
