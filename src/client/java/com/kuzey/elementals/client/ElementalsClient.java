package com.kuzey.elementals.client;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.client.render.ModEntityRenderers;
import com.kuzey.elementals.network.AbilityStatePayload;
import com.kuzey.elementals.network.ElementSyncPayload;
import com.kuzey.elementals.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.render.BlockRenderLayer;

/** Item models (bow pull, compass needle) are data-driven in 1.21.11, see assets/elementals/items. */
public class ElementalsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(ElementSyncPayload.ID, (payload, context) -> ClientState.element = Element.byOrdinal(payload.element()));
		ClientPlayNetworking.registerGlobalReceiver(AbilityStatePayload.ID, (payload, context) -> {
			ClientState.maceHighlight = payload.maceHighlight();
			ClientState.maceBonus = payload.maceBonus();
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());

		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Elementals.id("element_slot"), ElementHud::render);
		BlockRenderLayerMap.putBlocks(BlockRenderLayer.TRANSLUCENT, ModBlocks.AETHER_PORTAL, ModBlocks.LIGHTNING_PORTAL,
			ModBlocks.SKY_GLASS, ModBlocks.FULGURITE_GLASS);
		BlockRenderLayerMap.putBlocks(BlockRenderLayer.CUTOUT, ModBlocks.SKYROOT_LEAVES, ModBlocks.SKYBLOOM, ModBlocks.STORM_SHRUB);
		ModEntityRenderers.register();
	}
}
