package com.kuzey.elementals.client.mixin;

import com.kuzey.elementals.client.MaceHighlight;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
	@Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
	private void elementals$maceHighlightColor(CallbackInfoReturnable<Integer> cir) {
		Entity self = (Entity) (Object) this;
		if (self.getEntityWorld() == null || !self.getEntityWorld().isClient()) {
			return;
		}
		Integer color = MaceHighlight.colorFor(self);
		if (color != null) {
			cir.setReturnValue(color);
		}
	}
}
