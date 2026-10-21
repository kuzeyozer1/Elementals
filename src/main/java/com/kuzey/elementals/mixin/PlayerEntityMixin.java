package com.kuzey.elementals.mixin;

import com.kuzey.elementals.item.ElementalGear;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Unit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Lightning Bow needs no arrows: it always shoots a plain arrow that cannot be picked up. */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
	@Inject(method = "getProjectileType", at = @At("HEAD"), cancellable = true)
	private void elementals$freeArrows(ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
		if (ElementalGear.LIGHTNING_BOW.is(stack)) {
			ItemStack arrow = new ItemStack(Items.ARROW);
			arrow.set(DataComponentTypes.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
			cir.setReturnValue(arrow);
		}
	}
}
