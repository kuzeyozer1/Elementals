package com.kuzey.elementals.mixin;

import com.kuzey.elementals.item.ElementalGear;
import com.kuzey.elementals.item.GuideBooks;
import com.kuzey.elementals.registry.ModItems;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Old Elementals weapons and armor (from /give, recipes or old worlds) become the vanilla-based gear, and the books become written books. */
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
			} else if (stack.isOf(Items.WRITTEN_BOOK) || stack.isOf(ModItems.GUIDE_BOOK) || stack.isOf(ModItems.PVP_BOOK)) {
				ItemStack book = GuideBooks.update(stack);
				if (book != null) {
					book.setCount(stack.getCount());
					inventory.setStack(i, book);
				}
			}
		}
	}
}
