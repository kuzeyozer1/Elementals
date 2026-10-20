package com.kuzey.elementals;

import com.kuzey.elementals.ability.AbilityManager;
import com.kuzey.elementals.command.ElementalsCommand;
import com.kuzey.elementals.network.ModNetworking;
import com.kuzey.elementals.portal.PortalEvents;
import com.kuzey.elementals.registry.ModAttachments;
import com.kuzey.elementals.registry.ModBlocks;
import com.kuzey.elementals.registry.ModEntities;
import com.kuzey.elementals.registry.ModItemGroup;
import com.kuzey.elementals.registry.ModItems;
import com.kuzey.elementals.registry.ModWorldgen;
import com.kuzey.elementals.world.LightningDimension;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Elementals implements ModInitializer {
	public static final String MOD_ID = "elementals";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModAttachments.register();
		ModBlocks.register();
		ModItems.register();
		ModEntities.register();
		ModItemGroup.register();
		ModWorldgen.register();
		ModNetworking.register();
		AbilityManager.register();
		ElementalsCommand.register();
		PortalEvents.register();
		LightningDimension.register();
	}
}
