package com.kuzey.elementals.registry;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.item.ElementPotionItem;
import com.kuzey.elementals.item.ElementalGear;
import com.kuzey.elementals.item.FlintAndCopperItem;
import com.kuzey.elementals.item.TempleCompassItem;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.WeaponComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.MaceItem;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.TridentItem;
import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentAsset;
import net.minecraft.item.equipment.EquipmentAssetKeys;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Rarity;

public final class ModItems {
	public static final TagKey<Item> REPAIRS_EARTH_ARMOR = TagKey.of(RegistryKeys.ITEM, Elementals.id("repairs_earth_armor"));
	public static final RegistryKey<EquipmentAsset> EARTH_EQUIPMENT = RegistryKey.of(EquipmentAssetKeys.REGISTRY_KEY, Elementals.id("earth"));

	/** 5/10/8/5 armor (2 more per piece than netherite), with netherite toughness and knockback resistance. */
	public static final ArmorMaterial EARTH_ARMOR_MATERIAL = new ArmorMaterial(
		37,
		new EnumMap<>(Map.of(
			EquipmentType.BOOTS, 5,
			EquipmentType.LEGGINGS, 8,
			EquipmentType.CHESTPLATE, 10,
			EquipmentType.HELMET, 5,
			EquipmentType.BODY, 13
		)),
		15,
		SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
		3.0F,
		0.1F,
		REPAIRS_EARTH_ARMOR,
		EARTH_EQUIPMENT
	);

	public static final Item FIRE_ORE = register("fire_ore", Item::new, new Item.Settings().fireproof());
	public static final Item WIND_ORE = register("wind_ore", Item::new, new Item.Settings());
	public static final Item WATER_ORE = register("water_ore", Item::new, new Item.Settings());
	public static final Item LIGHTNING_ORE = register("lightning_ore", Item::new, new Item.Settings());
	public static final Item EARTH_ORE = register("earth_ore", Item::new, new Item.Settings());
	public static final Item ELEMENTAL_STICK = register("elemental_stick", Item::new, new Item.Settings());

	public static final Item FIRE_POTION = potion("fire_potion", Element.FIRE);
	public static final Item WIND_POTION = potion("wind_potion", Element.WIND);
	public static final Item WATER_POTION = potion("water_potion", Element.WATER);
	public static final Item LIGHTNING_POTION = potion("lightning_potion", Element.LIGHTNING);
	public static final Item EARTH_POTION = potion("earth_potion", Element.EARTH);

	// The weapons and armor below hold the stats of the elemental gear, which is made from vanilla items (see ElementalGear).
	// 1 (player base) + 4 (netherite) + 7 = 12 attack damage.
	public static final Item FIRE_SWORD = register("fire_sword", Item::new,
		new Item.Settings().sword(ToolMaterial.NETHERITE, 7.0F, -2.4F).fireproof().rarity(Rarity.EPIC));
	public static final Item WIND_MACE = register("wind_mace", Item::new, new Item.Settings()
		.rarity(Rarity.EPIC)
		.maxDamage(1000)
		.component(DataComponentTypes.TOOL, MaceItem.createToolComponent())
		.attributeModifiers(MaceItem.createAttributeModifiers())
		.enchantable(15)
		.component(DataComponentTypes.WEAPON, new WeaponComponent(1)));
	public static final Item WATER_TRIDENT = register("water_trident", Item::new, new Item.Settings()
		.rarity(Rarity.EPIC)
		.maxDamage(1000)
		.attributeModifiers(TridentItem.createAttributeModifiers())
		.component(DataComponentTypes.TOOL, TridentItem.createToolComponent())
		.enchantable(1)
		.component(DataComponentTypes.WEAPON, new WeaponComponent(1)));
	public static final Item LIGHTNING_BOW = register("lightning_bow", Item::new, new Item.Settings().rarity(Rarity.EPIC).maxDamage(1000).enchantable(1));

	public static final Item EARTH_HELMET = earthArmor("earth_helmet", EquipmentType.HELMET);
	public static final Item EARTH_CHESTPLATE = earthArmor("earth_chestplate", EquipmentType.CHESTPLATE);
	public static final Item EARTH_LEGGINGS = earthArmor("earth_leggings", EquipmentType.LEGGINGS);
	public static final Item EARTH_BOOTS = earthArmor("earth_boots", EquipmentType.BOOTS);

	public static final Item FLINT_AND_COPPER = register("flint_and_copper", FlintAndCopperItem::new, new Item.Settings().maxDamage(64));
	public static final Item TEMPLE_COMPASS = register("temple_compass", TempleCompassItem::new, new Item.Settings().maxCount(1));
	// Turn into written books in a player's inventory (see GuideBooks).
	public static final Item GUIDE_BOOK = register("guide_book", Item::new, new Item.Settings().maxCount(16));
	public static final Item PVP_BOOK = register("pvp_book", Item::new, new Item.Settings().maxCount(16));

	public static final Item CLOUD_SHEEP_SPAWN_EGG = spawnEgg("cloud_sheep", ModEntities.CLOUD_SHEEP);
	public static final Item SKY_GLIDER_SPAWN_EGG = spawnEgg("sky_glider", ModEntities.SKY_GLIDER);
	public static final Item STORM_WISP_SPAWN_EGG = spawnEgg("storm_wisp", ModEntities.STORM_WISP);
	public static final Item SPARK_SPAWN_EGG = spawnEgg("spark", ModEntities.SPARK);
	public static final Item STORM_GOLEM_SPAWN_EGG = spawnEgg("storm_golem", ModEntities.STORM_GOLEM);
	public static final Item FIRE_BOSS_SPAWN_EGG = spawnEgg("fire_boss", ModEntities.FIRE_BOSS);
	public static final Item WIND_BOSS_SPAWN_EGG = spawnEgg("wind_boss", ModEntities.WIND_BOSS);
	public static final Item WATER_BOSS_SPAWN_EGG = spawnEgg("water_boss", ModEntities.WATER_BOSS);
	public static final Item LIGHTNING_BOSS_SPAWN_EGG = spawnEgg("lightning_boss", ModEntities.LIGHTNING_BOSS);
	public static final Item EARTH_BOSS_SPAWN_EGG = spawnEgg("earth_boss", ModEntities.EARTH_BOSS);

	private ModItems() {
	}

	/** The element a held weapon belongs to, or null if it is not an elemental weapon. */
	public static Element weaponElement(ItemStack stack) {
		ElementalGear gear = ElementalGear.of(stack);
		return gear != null && gear.isWeapon() ? gear.element() : null;
	}

	public static Item potionFor(Element element) {
		return switch (element) {
			case FIRE -> FIRE_POTION;
			case WIND -> WIND_POTION;
			case WATER -> WATER_POTION;
			case LIGHTNING -> LIGHTNING_POTION;
			case EARTH -> EARTH_POTION;
		};
	}

	public static String weaponName(Element element) {
		return switch (element) {
			case FIRE -> "Fire Sword";
			case WIND -> "Wind Mace";
			case WATER -> "Water Trident";
			case LIGHTNING -> "Lightning Bow";
			case EARTH -> "Earth Armor";
		};
	}

	private static Item potion(String name, Element element) {
		return register(name, settings -> new ElementPotionItem(element, settings), new Item.Settings()
			.maxCount(1)
			.rarity(Rarity.RARE)
			.component(DataComponentTypes.CONSUMABLE, ConsumableComponents.DRINK)
			.useRemainder(Items.GLASS_BOTTLE));
	}

	private static Item earthArmor(String name, EquipmentType type) {
		return register(name, Item::new, new Item.Settings().armor(EARTH_ARMOR_MATERIAL, type).rarity(Rarity.EPIC));
	}

	private static Item spawnEgg(String name, EntityType<?> type) {
		return register(name + "_spawn_egg", SpawnEggItem::new, new Item.Settings().spawnEgg(type));
	}

	private static Item register(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Elementals.id(name));
		return Registry.register(Registries.ITEM, key, factory.apply(settings.registryKey(key)));
	}

	public static void register() {
	}
}
