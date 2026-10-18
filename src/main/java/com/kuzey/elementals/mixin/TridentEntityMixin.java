package com.kuzey.elementals.mixin;

import com.kuzey.elementals.item.WaterTridentItem;
import com.kuzey.elementals.registry.ModItems;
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
		if (stack.isOf(ModItems.WATER_TRIDENT) && cir.getReturnValueB() < WaterTridentItem.LOYALTY) {
			cir.setReturnValue((byte) WaterTridentItem.LOYALTY);
		}
	}
}
