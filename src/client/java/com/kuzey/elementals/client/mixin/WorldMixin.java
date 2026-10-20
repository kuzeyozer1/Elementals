package com.kuzey.elementals.client.mixin;

import com.kuzey.elementals.registry.ModBlocks;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Lightning Dimension always looks like a thunderstorm on the client. */
@Mixin(World.class)
public abstract class WorldMixin {
	@Inject(method = {"getRainGradient", "getThunderGradient"}, at = @At("HEAD"), cancellable = true)
	private void elementals$alwaysStormy(float delta, CallbackInfoReturnable<Float> cir) {
		World self = (World) (Object) this;
		if (self.isClient() && self.getRegistryKey() == ModBlocks.LIGHTNING_DIMENSION) {
			cir.setReturnValue(1.0F);
		}
	}
}
