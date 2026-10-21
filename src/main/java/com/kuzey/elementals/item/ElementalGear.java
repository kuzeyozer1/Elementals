package com.kuzey.elementals.item;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * The elemental weapons and armor are real vanilla items (a netherite sword, a mace, a trident, a bow and netherite armor),
 * so other mods see them as what they are. A tag in their custom data marks them as elemental gear; their name, model and
 * stats come from the matching Elementals item, which only exists so that /give, recipes and old worlds keep working:
 * those stacks turn into the vanilla-based ones as soon as they reach a player's inventory.
 */
public enum ElementalGear {
	FIRE_SWORD("fire_sword", Element.FIRE, () -> Items.NETHERITE_SWORD, Formatting.GOLD, Formatting.RED,
		"Passive: Fire Aspect II",
		"/elementals ability weapon1: +2 damage per hit (max +20)",
		"/elementals ability weapon2: +2 armor damage per hit (max +20)",
		"/elementals ability weaponpotion: both + Strength III"),
	WIND_MACE("wind_mace", Element.WIND, () -> Items.MACE, Formatting.AQUA, Formatting.WHITE,
		"Passive: Density V and Wind Burst II",
		"/elementals ability weapon1: launch 25 blocks, no fall damage",
		"/elementals ability weapon2: highlight players by hit outcome",
		"/elementals ability weaponpotion: launch 30, highlight, +3 damage"),
	WATER_TRIDENT("water_trident", Element.WATER, () -> Items.TRIDENT, Formatting.BLUE, Formatting.BLUE,
		"Passive: Loyalty III",
		"/elementals ability weapon1: next 3 thrown hits strike lightning",
		"/elementals ability weapon2: 15 damage for 5 seconds",
		"/elementals ability weaponpotion: both + lightning storm (20 blocks)"),
	LIGHTNING_BOW("lightning_bow", Element.LIGHTNING, () -> Items.BOW, Formatting.YELLOW, Formatting.YELLOW,
		"Passive: no arrows needed, Power V +2 damage",
		"/elementals ability weapon1: +4 damage for 5 seconds",
		"/elementals ability weapon2: hits strike lightning for 10 seconds",
		"/elementals ability weaponpotion: both + 5 armor damage for 7s"),
	EARTH_HELMET("earth_helmet", Element.EARTH, () -> Items.NETHERITE_HELMET, Formatting.GREEN, Formatting.GREEN),
	EARTH_CHESTPLATE("earth_chestplate", Element.EARTH, () -> Items.NETHERITE_CHESTPLATE, Formatting.GREEN, Formatting.GREEN),
	EARTH_LEGGINGS("earth_leggings", Element.EARTH, () -> Items.NETHERITE_LEGGINGS, Formatting.GREEN, Formatting.GREEN),
	EARTH_BOOTS("earth_boots", Element.EARTH, () -> Items.NETHERITE_BOOTS, Formatting.GREEN, Formatting.GREEN);

	/** Density V adds 0.5 damage per level for every block fallen. */
	public static final float DENSITY_PER_BLOCK = 2.5F;
	public static final int LOYALTY = 3;
	/** Base arrow damage of a Power V bow (2.0 + 3.0). The extra +2 is added on hit. */
	public static final double POWER_V_DAMAGE = 5.0;

	private static final String TAG = "elementals_gear";
	private static final Map<String, ElementalGear> BY_ID = new HashMap<>();
	private static final Map<Item, ElementalGear> BY_LEGACY_ITEM = new HashMap<>();

	static {
		for (ElementalGear gear : values()) {
			BY_ID.put(gear.id, gear);
		}
	}

	private final String id;
	private final Element element;
	private final Supplier<Item> base;
	private final Formatting passiveColor;
	private final Formatting potionColor;
	private final List<String> tooltip;

	ElementalGear(String id, Element element, Supplier<Item> base, Formatting passiveColor, Formatting potionColor, String... tooltip) {
		this.id = id;
		this.element = element;
		this.base = base;
		this.passiveColor = passiveColor;
		this.potionColor = potionColor;
		this.tooltip = List.of(tooltip);
	}

	public String id() {
		return id;
	}

	public Element element() {
		return element;
	}

	public boolean isWeapon() {
		return element != Element.EARTH;
	}

	/** The Elementals item that holds this gear's name, model and stats. */
	public Item legacyItem() {
		return Registries.ITEM.get(Elementals.id(id));
	}

	public boolean is(ItemStack stack) {
		return of(stack) == this;
	}

	/** A new piece of this gear: the vanilla item with this gear's components and tag. */
	public ItemStack create() {
		ItemStack stack = new ItemStack(base.get());
		Item legacy = legacyItem();
		stack.applyComponentsFrom(legacy.getComponents());
		// Armor computes its attribute modifiers instead of storing them as a component.
		AttributeModifiersComponent modifiers = legacy.getComponents().get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
		if (modifiers == null || modifiers.modifiers().isEmpty()) {
			stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, legacy.getAttributeModifiers());
		}
		// In 1.21.1 an item's name is not one of its components.
		stack.set(DataComponentTypes.ITEM_NAME, Text.translatable(legacy.getTranslationKey()));
		// The model of the matching Elementals item is used for it (see the client ItemRendererMixin).
		mark(stack);
		return stack;
	}

	private void mark(ItemStack stack) {
		NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putString(TAG, id));
	}

	/** Which elemental gear a stack is, or null for anything else (including plain vanilla items). */
	public static ElementalGear of(ItemStack stack) {
		NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
		if (data == null) {
			return null;
		}
		return BY_ID.get(data.copyNbt().getString(TAG));
	}

	/** The gear an old Elementals item stands for, or null. */
	public static ElementalGear ofLegacy(ItemStack stack) {
		if (BY_LEGACY_ITEM.isEmpty()) {
			for (ElementalGear gear : values()) {
				BY_LEGACY_ITEM.put(gear.legacyItem(), gear);
			}
		}
		return stack.isEmpty() ? null : BY_LEGACY_ITEM.get(stack.getItem());
	}

	/** Turns an old Elementals item into the vanilla-based gear, keeping its damage, enchantments and name. */
	public static ItemStack convert(ItemStack legacy) {
		ElementalGear gear = ofLegacy(legacy);
		if (gear == null) {
			return legacy;
		}
		ItemStack stack = gear.create();
		stack.applyChanges(legacy.getComponentChanges());
		stack.setCount(legacy.getCount());
		gear.mark(stack);
		return stack;
	}

	public void appendTooltip(List<Text> lines) {
		for (int i = 0; i < tooltip.size(); i++) {
			Formatting color = i == 0 ? passiveColor : i == tooltip.size() - 1 ? potionColor : Formatting.GRAY;
			lines.add(Text.literal(tooltip.get(i)).formatted(color));
		}
	}
}
