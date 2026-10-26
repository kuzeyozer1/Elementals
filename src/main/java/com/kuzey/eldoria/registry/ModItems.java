package com.kuzey.eldoria.registry;

import com.kuzey.eldoria.Eldoria;
import com.kuzey.eldoria.item.ManaPotionItem;
import com.kuzey.eldoria.item.StaffItem;
import com.kuzey.eldoria.magic.Spell;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentAsset;
import net.minecraft.item.equipment.EquipmentAssetKeys;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Rarity;

public final class ModItems {
	/** Every item that is not a block, in creative tab order. */
	public static final List<Item> ITEMS = new ArrayList<>();

	public static final TagKey<Item> MITHRIL_MATERIALS = TagKey.of(RegistryKeys.ITEM, Eldoria.id("mithril_tool_materials"));
	public static final RegistryKey<EquipmentAsset> MITHRIL_EQUIPMENT = RegistryKey.of(EquipmentAssetKeys.REGISTRY_KEY, Eldoria.id("mithril"));

	/** Between diamond and netherite: faster and longer lasting than diamond. */
	public static final ToolMaterial MITHRIL = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1800, 10.0F, 3.5F, 20, MITHRIL_MATERIALS);
	public static final ArmorMaterial MITHRIL_ARMOR = new ArmorMaterial(35, new EnumMap<>(Map.of(
		EquipmentType.BOOTS, 3, EquipmentType.LEGGINGS, 6, EquipmentType.CHESTPLATE, 8, EquipmentType.HELMET, 3, EquipmentType.BODY, 11)),
		20, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 2.5F, 0.05F, MITHRIL_MATERIALS, MITHRIL_EQUIPMENT);

	// Materials
	public static final Item MANA_SHARD = register("mana_shard", Item::new, new Item.Settings());
	public static final Item RAW_MITHRIL = register("raw_mithril", Item::new, new Item.Settings());
	public static final Item MITHRIL_INGOT = register("mithril_ingot", Item::new, new Item.Settings());
	public static final Item SUNSTONE_SHARD = register("sunstone_shard", Item::new, new Item.Settings());
	public static final Item ARCANE_DUST = register("arcane_dust", Item::new, new Item.Settings());
	public static final Item ARCHMAGE_HEART = register("archmage_heart", Item::new, new Item.Settings().rarity(Rarity.EPIC).maxCount(1));

	// Magic
	public static final Item APPRENTICE_STAFF = register("apprentice_staff", s -> new StaffItem(4, s), new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON));
	public static final Item ARCHMAGE_STAFF = register("archmage_staff", s -> new StaffItem(Spell.values().length, s),
		new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof());
	public static final Item MANA_POTION = register("mana_potion", s -> new ManaPotionItem(50.0F, s), new Item.Settings()
		.maxCount(16).rarity(Rarity.UNCOMMON).component(DataComponentTypes.CONSUMABLE, ConsumableComponents.DRINK).useRemainder(Items.GLASS_BOTTLE));

	// Food
	public static final Item STARFRUIT = register("starfruit", Item::new,
		new Item.Settings().food(new FoodComponent.Builder().nutrition(5).saturationModifier(0.8F).build()));
	public static final Item MOONBERRIES = register("moonberries", Item::new,
		new Item.Settings().food(new FoodComponent.Builder().nutrition(3).saturationModifier(0.4F).alwaysEdible().build()));
	public static final Item GLOWCAP_STEW = register("glowcap_stew", Item::new, new Item.Settings().maxCount(1)
		.food(new FoodComponent.Builder().nutrition(8).saturationModifier(0.9F).build()).useRemainder(Items.BOWL));

	// Mithril gear
	public static final Item MITHRIL_SWORD = register("mithril_sword", Item::new, new Item.Settings().sword(MITHRIL, 3.0F, -2.4F));
	public static final Item MITHRIL_PICKAXE = register("mithril_pickaxe", Item::new, new Item.Settings().pickaxe(MITHRIL, 1.0F, -2.8F));
	public static final Item MITHRIL_AXE = register("mithril_axe", s -> new AxeItem(MITHRIL, 5.0F, -3.0F, s), new Item.Settings());
	public static final Item MITHRIL_SHOVEL = register("mithril_shovel", s -> new ShovelItem(MITHRIL, 1.5F, -3.0F, s), new Item.Settings());
	public static final Item MITHRIL_HOE = register("mithril_hoe", s -> new HoeItem(MITHRIL, -3.0F, 0.0F, s), new Item.Settings());
	public static final Item MITHRIL_HELMET = armor("mithril_helmet", EquipmentType.HELMET);
	public static final Item MITHRIL_CHESTPLATE = armor("mithril_chestplate", EquipmentType.CHESTPLATE);
	public static final Item MITHRIL_LEGGINGS = armor("mithril_leggings", EquipmentType.LEGGINGS);
	public static final Item MITHRIL_BOOTS = armor("mithril_boots", EquipmentType.BOOTS);

	// Spawn eggs
	public static final Item CRYSTAL_GOLEM_SPAWN_EGG = spawnEgg("crystal_golem", ModEntities.CRYSTAL_GOLEM);
	public static final Item SHADE_SPAWN_EGG = spawnEgg("shade", ModEntities.SHADE);
	public static final Item MOSSBACK_SPAWN_EGG = spawnEgg("mossback", ModEntities.MOSSBACK);
	public static final Item EMBER_IMP_SPAWN_EGG = spawnEgg("ember_imp", ModEntities.EMBER_IMP);
	public static final Item FROST_WRAITH_SPAWN_EGG = spawnEgg("frost_wraith", ModEntities.FROST_WRAITH);
	public static final Item ARCHMAGE_SPAWN_EGG = spawnEgg("archmage", ModEntities.ARCHMAGE);

	private ModItems() {
	}

	private static Item armor(String name, EquipmentType type) {
		return register(name, Item::new, new Item.Settings().armor(MITHRIL_ARMOR, type));
	}

	private static Item spawnEgg(String name, EntityType<?> type) {
		return register(name + "_spawn_egg", SpawnEggItem::new, new Item.Settings().spawnEgg(type));
	}

	private static Item register(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Eldoria.id(name));
		Item item = Registry.register(Registries.ITEM, key, factory.apply(settings.registryKey(key)));
		ITEMS.add(item);
		return item;
	}

	public static void register() {
	}
}
