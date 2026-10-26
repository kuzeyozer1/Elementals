package com.kuzey.eldoria.client;

import com.kuzey.eldoria.Eldoria;
import com.kuzey.eldoria.registry.ModBlocks;
import com.kuzey.eldoria.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.entity.BlazeEntityRenderer;
import net.minecraft.client.render.entity.CowEntityRenderer;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.client.render.entity.EndermanEntityRenderer;
import net.minecraft.client.render.entity.EvokerEntityRenderer;
import net.minecraft.client.render.entity.IronGolemEntityRenderer;
import net.minecraft.client.render.entity.StrayEntityRenderer;
import net.minecraft.client.render.entity.state.CowEntityRenderState;
import net.minecraft.client.render.entity.state.EndermanEntityRenderState;
import net.minecraft.client.render.entity.state.EvokerEntityRenderState;
import net.minecraft.client.render.entity.state.IronGolemEntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.SkeletonEntityRenderState;
import net.minecraft.util.Identifier;

public class EldoriaClient implements ClientModInitializer {
	private static Identifier texture(String name) {
		return Eldoria.id("textures/entity/" + name + ".png");
	}

	@Override
	public void onInitializeClient() {
		BlockRenderLayerMap.putBlocks(BlockRenderLayer.CUTOUT,
			ModBlocks.SILVERWOOD_LEAVES, ModBlocks.DUSKWOOD_LEAVES, ModBlocks.SUNWOOD_LEAVES,
			ModBlocks.SILVERWOOD_SAPLING, ModBlocks.DUSKWOOD_SAPLING, ModBlocks.SUNWOOD_SAPLING,
			ModBlocks.STARBLOOM, ModBlocks.MOONPETAL, ModBlocks.EMBERLILY, ModBlocks.FROSTBELL, ModBlocks.GLOWCAP,
			ModBlocks.WHISPERFERN, ModBlocks.MANA_BLOSSOM);
		BlockRenderLayerMap.putBlocks(BlockRenderLayer.TRANSLUCENT, ModBlocks.FROST_CRYSTAL, ModBlocks.MANA_CRYSTAL_BLOCK);

		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Eldoria.id("mana"), ManaHud::render);

		Identifier crystalGolem = texture("crystal_golem");
		Identifier shade = texture("shade");
		Identifier mossback = texture("mossback");
		Identifier emberImp = texture("ember_imp");
		Identifier frostWraith = texture("frost_wraith");
		Identifier archmage = texture("archmage");
		EntityRendererRegistry.register(ModEntities.SPELL_PROJECTILE, EmptyEntityRenderer::new);
		EntityRendererRegistry.register(ModEntities.CRYSTAL_GOLEM, ctx -> new IronGolemEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(IronGolemEntityRenderState state) {
				return crystalGolem;
			}
		});
		EntityRendererRegistry.register(ModEntities.SHADE, ctx -> new EndermanEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(EndermanEntityRenderState state) {
				return shade;
			}
		});
		EntityRendererRegistry.register(ModEntities.MOSSBACK, ctx -> new CowEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(CowEntityRenderState state) {
				return mossback;
			}
		});
		EntityRendererRegistry.register(ModEntities.EMBER_IMP, ctx -> new BlazeEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(LivingEntityRenderState state) {
				return emberImp;
			}
		});
		EntityRendererRegistry.register(ModEntities.FROST_WRAITH, ctx -> new StrayEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(SkeletonEntityRenderState state) {
				return frostWraith;
			}
		});
		EntityRendererRegistry.register(ModEntities.ARCHMAGE, ctx -> new EvokerEntityRenderer<>(ctx) {
			@Override
			public Identifier getTexture(EvokerEntityRenderState state) {
				return archmage;
			}
		});
	}
}
