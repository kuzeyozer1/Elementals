package com.kuzey.elementals.client.mixin;

import com.kuzey.elementals.item.ElementalGear;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.item.ItemModels;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The elemental gear is made of vanilla items but is drawn with the model of the matching Elementals item. */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
	@Shadow
	@Final
	private ItemModels models;

	@Inject(method = "getModel", at = @At("HEAD"), cancellable = true)
	private void elementals$gearModel(ItemStack stack, @Nullable World world, @Nullable LivingEntity entity, int seed, CallbackInfoReturnable<BakedModel> cir) {
		ElementalGear gear = ElementalGear.of(stack);
		if (gear != null) {
			BakedModel model = models.getModel(gear.legacyItem());
			BakedModel overridden = model.getOverrides().apply(model, stack, world instanceof ClientWorld clientWorld ? clientWorld : null, entity, seed);
			cir.setReturnValue(overridden == null ? models.getModelManager().getMissingModel() : overridden);
		}
	}

	/** Keeps the Water Trident from being swapped for the vanilla trident model. */
	@WrapOperation(
		method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IILnet/minecraft/client/render/model/BakedModel;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z")
	)
	private boolean elementals$noVanillaTridentModel(ItemStack stack, Item item, Operation<Boolean> original) {
		return ElementalGear.of(stack) == null && original.call(stack, item);
	}
}
