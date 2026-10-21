package com.kuzey.elementals.client.mixin;

import com.kuzey.elementals.item.ElementalGear;
import com.kuzey.elementals.registry.ModItems;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Earth Armor is netherite armor, worn with the Earth Armor texture. */
@Mixin(ArmorFeatureRenderer.class)
public abstract class ArmorFeatureRendererMixin {
	@WrapOperation(method = "renderArmor", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ArmorMaterial$Layer;getTexture(Z)Lnet/minecraft/util/Identifier;"))
	private Identifier elementals$earthTexture(ArmorMaterial.Layer layer, boolean inner, Operation<Identifier> original, @Local ItemStack stack) {
		ElementalGear gear = ElementalGear.of(stack);
		if (gear != null && !gear.isWeapon()) {
			return ModItems.EARTH_ARMOR_MATERIAL.value().layers().get(0).getTexture(inner);
		}
		return original.call(layer, inner);
	}
}
