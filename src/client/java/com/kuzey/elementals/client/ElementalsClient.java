package com.kuzey.elementals.client;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.client.render.ModEntityRenderers;
import com.kuzey.elementals.network.MaceHighlightPayload;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import com.kuzey.elementals.network.ElementSyncPayload;
import com.kuzey.elementals.registry.ModBlocks;
import com.kuzey.elementals.registry.ModItems;
import com.kuzey.elementals.item.ElementalGear;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.item.CompassAnglePredicateProvider;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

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

		HudRenderCallback.EVENT.register(ElementHud::render);
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(), ModBlocks.AETHER_PORTAL, ModBlocks.LIGHTNING_PORTAL,
			ModBlocks.SKY_GLASS, ModBlocks.FULGURITE_GLASS);
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutoutMipped(), ModBlocks.SKYROOT_LEAVES);
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), ModBlocks.SKYBLOOM, ModBlocks.STORM_SHRUB);
		ModEntityRenderers.register();

		ModelPredicateProviderRegistry.register(ModItems.TEMPLE_COMPASS, Identifier.ofVanilla("angle"), new CompassAnglePredicateProvider((world, stack, entity) -> {
			LodestoneTrackerComponent tracker = stack.get(DataComponentTypes.LODESTONE_TRACKER);
			return tracker == null ? null : tracker.target().orElse(null);
		}));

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
