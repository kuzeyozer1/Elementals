package com.kuzey.elementals.client.render;

import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.registry.ModEntities;
import net.minecraft.client.render.entity.BlazeEntityRenderer;
import net.minecraft.client.render.entity.BreezeEntityRenderer;
import net.minecraft.client.render.entity.ElderGuardianEntityRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.EvokerEntityRenderer;
import net.minecraft.client.render.entity.IronGolemEntityRenderer;
import net.minecraft.client.render.entity.ParrotEntityRenderer;
import net.minecraft.client.render.entity.RavagerEntityRenderer;
import net.minecraft.client.render.entity.SheepEntityRenderer;
import net.minecraft.client.render.entity.SilverfishEntityRenderer;
import net.minecraft.client.render.entity.state.IronGolemEntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.ParrotEntityRenderState;
import net.minecraft.client.render.entity.state.SheepEntityRenderState;
import net.minecraft.util.Identifier;

/** Mobs reuse vanilla models with their own textures; bosses are scaled-up vanilla mobs. */
public final class ModEntityRenderers {
	private static final Identifier CLOUD_SHEEP = Elementals.id("textures/entity/cloud_sheep.png");
	private static final Identifier SKY_GLIDER = Elementals.id("textures/entity/sky_glider.png");
	private static final Identifier STORM_WISP = Elementals.id("textures/entity/storm_wisp.png");
	private static final Identifier SPARK = Elementals.id("textures/entity/spark.png");
	private static final Identifier STORM_GOLEM = Elementals.id("textures/entity/storm_golem.png");

	private ModEntityRenderers() {
	}

	public static void register() {
		EntityRendererRegistry.register(ModEntities.CLOUD_SHEEP, ctx -> new SheepEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(SheepEntityRenderState state) {
				return CLOUD_SHEEP;
			}
		});
		EntityRendererRegistry.register(ModEntities.SKY_GLIDER, ctx -> new ParrotEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(ParrotEntityRenderState state) {
				return SKY_GLIDER;
			}
		});
		EntityRendererRegistry.register(ModEntities.STORM_WISP, ctx -> new BlazeEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(LivingEntityRenderState state) {
				return STORM_WISP;
			}
		});
		EntityRendererRegistry.register(ModEntities.SPARK, ctx -> new SilverfishEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(LivingEntityRenderState state) {
				return SPARK;
			}
		});
		EntityRendererRegistry.register(ModEntities.STORM_GOLEM, ctx -> new IronGolemEntityRenderer(ctx) {
			@Override
			public Identifier getTexture(IronGolemEntityRenderState state) {
				return STORM_GOLEM;
			}
		});

		EntityRendererRegistry.register(ModEntities.FIRE_BOSS, BlazeEntityRenderer::new);
		EntityRendererRegistry.register(ModEntities.WIND_BOSS, BreezeEntityRenderer::new);
		EntityRendererRegistry.register(ModEntities.WATER_BOSS, ElderGuardianEntityRenderer::new);
		EntityRendererRegistry.register(ModEntities.LIGHTNING_BOSS, EvokerEntityRenderer::new);
		EntityRendererRegistry.register(ModEntities.EARTH_BOSS, RavagerEntityRenderer::new);
	}
}
