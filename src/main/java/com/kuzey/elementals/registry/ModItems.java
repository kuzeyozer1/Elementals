package com.kuzey.elementals.registry;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.item.ElementPotionItem;
import com.kuzey.elementals.item.ElementalGear;
import com.kuzey.elementals.item.FlintAndCopperItem;
import com.kuzey.elementals.item.TempleCompassItem;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.item.TridentItem;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Rarity;

public final class ModItems {
	public static final Item FIRE_ORE = register("fire_ore", new Item(new Item.Settings().fireproof()));
	public static final Item WIND_ORE = register("wind_ore", new Item(new Item.Settings()));
	public static final Item WATER_ORE = register("water_ore", new Item(new Item.Settings()));
	public static final Item LIGHTNING_ORE = register("lightning_ore", new Item(new Item.Settings()));
	public static final Item EARTH_ORE = register("earth_ore", new Item(new Item.Settings()));
	public static final Item ELEMENTAL_STICK = register("elemental_stick", new Item(new Item.Settings()));

	public static final Item FIRE_POTION = register("fire_potion", new ElementPotionItem(Element.FIRE, new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
	public static final Item WIND_POTION = register("wind_potion", new ElementPotionItem(Element.WIND, new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
	public static final Item WATER_POTION = register("water_potion", new ElementPotionItem(Element.WATER, new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
	public static final Item LIGHTNING_POTION = register("lightning_potion", new ElementPotionItem(Element.LIGHTNING, new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
	public static final Item EARTH_POTION = register("earth_potion", new ElementPotionItem(Element.EARTH, new Item.Settings().maxCount(1).rarity(Rarity.RARE)));

	// 1 (player base) + 4 (netherite) + 7 = 12 attack damage.
	// The weapons and armor below hold the stats of the elemental gear, which is made from vanilla items (see ElementalGear).
	public static final Item FIRE_SWORD = register("fire_sword", new SwordItem(
		ToolMaterials.NETHERITE,
		new Item.Settings().fireproof().rarity(Rarity.EPIC).attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.NETHERITE, 7, -2.4F))
	));
	public static final Item WIND_MACE = register("wind_mace", new Item(
		new Item.Settings()
			.rarity(Rarity.EPIC)
			.maxDamage(1000)
			.component(DataComponentTypes.TOOL, MaceItem.createToolComponent())
			.attributeModifiers(MaceItem.createAttributeModifiers())
	));
	public static final Item WATER_TRIDENT = register("water_trident", new Item(
		new Item.Settings()
			.rarity(Rarity.EPIC)
			.maxDamage(1000)
			.attributeModifiers(TridentItem.createAttributeModifiers())
			.component(DataComponentTypes.TOOL, TridentItem.createToolComponent())
	));
	public static final Item LIGHTNING_BOW = register("lightning_bow", new Item(new Item.Settings().rarity(Rarity.EPIC).maxDamage(1000)));

	public static final RegistryEntry<ArmorMaterial> EARTH_ARMOR_MATERIAL = Registry.registerReference(
		Registries.ARMOR_MATERIAL,
		Elementals.id("earth"),
		new ArmorMaterial(
			new EnumMap<>(Map.of(
				ArmorItem.Type.HELMET, 5,
				ArmorItem.Type.CHESTPLATE, 10,
				ArmorItem.Type.LEGGINGS, 8,
				ArmorItem.Type.BOOTS, 5,
				ArmorItem.Type.BODY, 13
			)),
			15,
			SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
			() -> Ingredient.ofItems(EARTH_ORE),
			List.of(new ArmorMaterial.Layer(Elementals.id("earth"))),
			3.0F,
			0.1F
		)
	);

	public static final Item EARTH_HELMET = register("earth_helmet", earthArmor(ArmorItem.Type.HELMET));
	public static final Item EARTH_CHESTPLATE = register("earth_chestplate", earthArmor(ArmorItem.Type.CHESTPLATE));
	public static final Item EARTH_LEGGINGS = register("earth_leggings", earthArmor(ArmorItem.Type.LEGGINGS));
	public static final Item EARTH_BOOTS = register("earth_boots", earthArmor(ArmorItem.Type.BOOTS));

	public static final Item FLINT_AND_COPPER = register("flint_and_copper", new FlintAndCopperItem(new Item.Settings().maxDamage(64)));

	public static final Item TEMPLE_COMPASS = register("temple_compass", new TempleCompassItem(new Item.Settings().maxCount(1)));
	// Turn into written books in a player's inventory (see GuideBooks).
	public static final Item GUIDE_BOOK = register("guide_book", new Item(new Item.Settings().maxCount(16)));
	public static final Item PVP_BOOK = register("pvp_book", new Item(new Item.Settings().maxCount(16)));

	public static final Item CLOUD_SHEEP_SPAWN_EGG = spawnEgg("cloud_sheep", ModEntities.CLOUD_SHEEP, 0xF4F8FF, 0xBFD8FF);
	public static final Item SKY_GLIDER_SPAWN_EGG = spawnEgg("sky_glider", ModEntities.SKY_GLIDER, 0x8FD3FF, 0xFFFFFF);
	public static final Item STORM_WISP_SPAWN_EGG = spawnEgg("storm_wisp", ModEntities.STORM_WISP, 0x3A6FD8, 0xE7F25C);
	public static final Item SPARK_SPAWN_EGG = spawnEgg("spark", ModEntities.SPARK, 0xFFE83B, 0xFFFFFF);
	public static final Item STORM_GOLEM_SPAWN_EGG = spawnEgg("storm_golem", ModEntities.STORM_GOLEM, 0x3B3F4A, 0xF2D33A);
	public static final Item FIRE_BOSS_SPAWN_EGG = spawnEgg("fire_boss", ModEntities.FIRE_BOSS, 0x8E1B0F, 0xFFAA22);
	public static final Item WIND_BOSS_SPAWN_EGG = spawnEgg("wind_boss", ModEntities.WIND_BOSS, 0xDDEEFF, 0x6FA8DC);
	public static final Item WATER_BOSS_SPAWN_EGG = spawnEgg("water_boss", ModEntities.WATER_BOSS, 0x1A4C9E, 0x5FE0D0);
	public static final Item LIGHTNING_BOSS_SPAWN_EGG = spawnEgg("lightning_boss", ModEntities.LIGHTNING_BOSS, 0x2B2B3A, 0xFFE83B);
	public static final Item EARTH_BOSS_SPAWN_EGG = spawnEgg("earth_boss", ModEntities.EARTH_BOSS, 0x4E3B24, 0x5DA33A);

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

	private static Item earthArmor(ArmorItem.Type type) {
		return new ArmorItem(EARTH_ARMOR_MATERIAL, type, new Item.Settings().rarity(Rarity.EPIC).maxDamage(type.getMaxDamage(37)));
	}

	private static Item spawnEgg(String name, EntityType<? extends MobEntity> type, int primary, int secondary) {
		return register(name + "_spawn_egg", new SpawnEggItem(type, primary, secondary, new Item.Settings()));
	}

	private static Item register(String name, Item item) {
		return Registry.register(Registries.ITEM, Elementals.id(name), item);
	}

	public static void register() {
	}
}
