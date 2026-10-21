package com.kuzey.elementals.client;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.client.render.ModEntityRenderers;
import com.kuzey.elementals.network.MaceHighlightPayload;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import com.kuzey.elementals.network.ElementSyncPayload;
import com.kuzey.elementals.registry.ModBlocks;
import com.kuzey.elementals.item.ElementalGear;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.text.Text;

/** Item models (bow pull, compass needle) are data-driven in 1.21.11, see assets/elementals/items. */
public class ElementalsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(ElementSyncPayload.ID, (payload, context) -> ClientState.element = Element.byOrdinal(payload.element()));
		ClientPlayNetworking.registerGlobalReceiver(MaceHighlightPayload.ID, (payload, context) -> {
			Int2IntOpenHashMap colors = new Int2IntOpenHashMap();
			for (int i = 0; i < payload.entityIds().size(); i++) {
				colors.put((int) payload.entityIds().get(i), (int) payload.colors().get(i));
			}
			ClientState.highlightColors = colors;
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());

		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Elementals.id("element_slot"), ElementHud::render);
		BlockRenderLayerMap.putBlocks(BlockRenderLayer.TRANSLUCENT, ModBlocks.AETHER_PORTAL, ModBlocks.LIGHTNING_PORTAL,
			ModBlocks.SKY_GLASS, ModBlocks.FULGURITE_GLASS);
		BlockRenderLayerMap.putBlocks(BlockRenderLayer.CUTOUT, ModBlocks.SKYROOT_LEAVES, ModBlocks.SKYBLOOM, ModBlocks.STORM_SHRUB);
		ModEntityRenderers.register();

		// The elemental gear is made of vanilla items, so its ability lines are added here, under the item name.
		ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
			ElementalGear gear = ElementalGear.of(stack);
			if (gear != null && !lines.isEmpty()) {
				List<Text> extra = new ArrayList<>();
				gear.appendTooltip(extra);
				lines.addAll(1, extra);
			}
		});
	}
}
