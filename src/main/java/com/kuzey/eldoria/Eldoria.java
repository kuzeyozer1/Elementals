package com.kuzey.eldoria;

import com.kuzey.eldoria.magic.Mana;
import com.kuzey.eldoria.registry.ModAttachments;
import com.kuzey.eldoria.registry.ModBlocks;
import com.kuzey.eldoria.registry.ModEntities;
import com.kuzey.eldoria.registry.ModItemGroup;
import com.kuzey.eldoria.registry.ModItems;
import com.kuzey.eldoria.registry.ModSounds;
import com.kuzey.eldoria.registry.ModWorldgen;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Eldoria implements ModInitializer {
	public static final String MOD_ID = "eldoria";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModSounds.register();
		ModAttachments.register();
		ModBlocks.register();
		ModItems.register();
		ModEntities.register();
		ModItemGroup.register();
		ModWorldgen.register();
		Mana.register();
	}
}
