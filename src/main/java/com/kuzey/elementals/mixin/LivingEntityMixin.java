package com.kuzey.elementals.mixin;

import com.kuzey.elementals.ability.AbilityManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true)
	private float elementals$modifyDamage(float amount, ServerWorld world, DamageSource source) {
		return AbilityManager.onDamage((LivingEntity) (Object) this, source, amount);
	}

	@ModifyVariable(method = "applyDamage", at = @At("HEAD"), argsOnly = true)
	private float elementals$pendingBonus(float amount, ServerWorld world, DamageSource source) {
		return AbilityManager.applyPendingBonus((LivingEntity) (Object) this, source, amount);
	}
}
