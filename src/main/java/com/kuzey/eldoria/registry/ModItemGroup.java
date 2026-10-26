package com.kuzey.eldoria.registry;

import com.kuzey.eldoria.Eldoria;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

public final class ModItemGroup {
	public static final ItemGroup ELDORIA = Registry.register(Registries.ITEM_GROUP, Eldoria.id("eldoria"), FabricItemGroup.builder()
		.icon(() -> new ItemStack(ModItems.ARCHMAGE_STAFF))
		.displayName(Text.translatable("itemGroup.eldoria"))
		.entries((context, entries) -> {
			for (Item item : ModItems.ITEMS) {
				entries.add(item);
			}
			for (Block block : ModBlocks.WITH_ITEMS) {
				entries.add(block);
			}
		})
		.build());

	private ModItemGroup() {
	}

	public static void register() {
	}
}
