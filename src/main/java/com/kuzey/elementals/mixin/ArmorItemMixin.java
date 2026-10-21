package com.kuzey.elementals.mixin;

import com.kuzey.elementals.item.ElementalGear;
import com.kuzey.elementals.registry.ModItems;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Earth Armor is repaired with Earth Ore, not netherite. */
@Mixin(ArmorItem.class)
public abstract class ArmorItemMixin {
	@Inject(method = "canRepair", at = @At("HEAD"), cancellable = true)
	private void elementals$earthRepair(ItemStack stack, ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
		ElementalGear gear = ElementalGear.of(stack);
		if (gear != null && !gear.isWeapon()) {
			cir.setReturnValue(ingredient.isOf(ModItems.EARTH_ORE));
		}
	}
}
