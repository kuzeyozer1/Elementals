package com.kuzey.elementals.client.mixin;

import com.kuzey.elementals.client.MaceHighlight;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
	@Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
	private void elementals$maceHighlight(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (MaceHighlight.colorFor(entity) != null) {
			cir.setReturnValue(true);
		}
	}
}
