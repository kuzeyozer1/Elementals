package com.kuzey.elementals.registry;

import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.item.ElementalGear;
import com.kuzey.elementals.item.GuideBooks;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

public final class ModItemGroup {
	public static final ItemGroup ELEMENTALS = Registry.register(
		Registries.ITEM_GROUP,
		Elementals.id("elementals"),
		FabricItemGroup.builder()
			.icon(() -> new ItemStack(ModItems.FIRE_POTION))
			.displayName(Text.translatable("itemGroup.elementals"))
			.entries((context, entries) -> Registries.ITEM.getIds().stream()
				.filter(id -> id.getNamespace().equals(Elementals.MOD_ID))
				.sorted()
				.map(Registries.ITEM::get)
				.forEach(item -> {
					ItemStack stack = new ItemStack(item);
					ItemStack book = GuideBooks.update(stack);
					entries.add(ElementalGear.ofLegacy(stack) != null ? ElementalGear.convert(stack) : book != null ? book : stack);
				}))
			.build()
	);

	private ModItemGroup() {
	}

	public static void register() {
	}
}
