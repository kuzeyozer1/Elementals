package com.kuzey.elementals.mixin;

import com.kuzey.elementals.item.ElementalGear;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the Water Trident built-in Loyalty III. */
@Mixin(TridentEntity.class)
public abstract class TridentEntityMixin {
	@Inject(method = "getLoyalty", at = @At("RETURN"), cancellable = true)
	private void elementals$builtInLoyalty(ItemStack stack, CallbackInfoReturnable<Byte> cir) {
		if (ElementalGear.WATER_TRIDENT.is(stack) && cir.getReturnValueB() < ElementalGear.LOYALTY) {
			cir.setReturnValue((byte) ElementalGear.LOYALTY);
		}
	}
}
