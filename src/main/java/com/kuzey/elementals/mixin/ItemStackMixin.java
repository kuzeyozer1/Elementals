package com.kuzey.elementals.mixin;

import com.kuzey.elementals.item.ElementalGear;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the Fire Sword built-in Fire Aspect II. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@Inject(method = "postHit", at = @At("HEAD"))
	private void elementals$fireAspect(LivingEntity target, PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
		if (ElementalGear.FIRE_SWORD.is((ItemStack) (Object) this)) {
			// Fire Aspect II: 4 seconds per level.
			target.setOnFireFor(8.0F);
		}
	}
}
