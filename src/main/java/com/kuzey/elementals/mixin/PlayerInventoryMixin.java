package com.kuzey.elementals.mixin;

import com.kuzey.elementals.item.ElementalGear;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Old Elementals weapons and armor (from /give, recipes or old worlds) become the vanilla-based gear. */
@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryMixin {
	@Shadow
	@Final
	public PlayerEntity player;

	@Inject(method = "updateItems", at = @At("HEAD"))
	private void elementals$convertGear(CallbackInfo ci) {
		if (player.getEntityWorld().isClient()) {
			return;
		}
		PlayerInventory inventory = (PlayerInventory) (Object) this;
		for (int i = 0; i < inventory.size(); i++) {
			ItemStack stack = inventory.getStack(i);
			if (ElementalGear.ofLegacy(stack) != null) {
				inventory.setStack(i, ElementalGear.convert(stack));
			}
		}
	}
}
