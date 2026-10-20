package com.kuzey.elementals.client;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.client.render.ModEntityRenderers;
import com.kuzey.elementals.network.AbilityStatePayload;
import com.kuzey.elementals.network.ElementSyncPayload;
import com.kuzey.elementals.registry.ModBlocks;
import com.kuzey.elementals.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.item.CompassAnglePredicateProvider;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.util.Identifier;

public class ElementalsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(ElementSyncPayload.ID, (payload, context) -> ClientState.element = Element.byOrdinal(payload.element()));
		ClientPlayNetworking.registerGlobalReceiver(AbilityStatePayload.ID, (payload, context) -> {
			ClientState.maceHighlight = payload.maceHighlight();
			ClientState.maceBonus = payload.maceBonus();
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());

		HudRenderCallback.EVENT.register(ElementHud::render);
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(), ModBlocks.AETHER_PORTAL, ModBlocks.LIGHTNING_PORTAL,
			ModBlocks.SKY_GLASS, ModBlocks.FULGURITE_GLASS);
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutoutMipped(), ModBlocks.SKYROOT_LEAVES);
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), ModBlocks.SKYBLOOM, ModBlocks.STORM_SHRUB);
		ModEntityRenderers.register();

		ModelPredicateProviderRegistry.register(ModItems.LIGHTNING_BOW, Identifier.ofVanilla("pull"), (stack, world, entity, seed) ->
			entity == null || entity.getActiveItem() != stack ? 0.0F : (stack.getMaxUseTime(entity) - entity.getItemUseTimeLeft()) / 20.0F);
		ModelPredicateProviderRegistry.register(ModItems.LIGHTNING_BOW, Identifier.ofVanilla("pulling"), (stack, world, entity, seed) ->
			entity != null && entity.isUsingItem() && entity.getActiveItem() == stack ? 1.0F : 0.0F);
		ModelPredicateProviderRegistry.register(ModItems.TEMPLE_COMPASS, Identifier.ofVanilla("angle"), new CompassAnglePredicateProvider((world, stack, entity) -> {
			LodestoneTrackerComponent tracker = stack.get(DataComponentTypes.LODESTONE_TRACKER);
			return tracker == null ? null : tracker.target().orElse(null);
		}));
	}
}
