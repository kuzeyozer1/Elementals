package com.kuzey.elementals.mixin;

import com.kuzey.elementals.item.ElementalGear;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.world.World;
import net.minecraft.world.explosion.AdvancedExplosionBehavior;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the Wind Mace built-in Density V and Wind Burst II. */
@Mixin(MaceItem.class)
public abstract class MaceItemMixin {
	/** Knockback multiplier of vanilla Wind Burst II. */
	private static final float WIND_BURST_KNOCKBACK = 1.75F;
	private static final float WIND_BURST_RADIUS = 3.5F;

	@Inject(method = "getBonusAttackDamage", at = @At("RETURN"), cancellable = true)
	private void elementals$density(Entity target, float baseAttackDamage, DamageSource damageSource, CallbackInfoReturnable<Float> cir) {
		float bonus = cir.getReturnValueF();
		if (bonus > 0.0F && damageSource.getSource() instanceof LivingEntity attacker && ElementalGear.WIND_MACE.is(damageSource.getWeaponStack())) {
			cir.setReturnValue(bonus + ElementalGear.DENSITY_PER_BLOCK * (float) attacker.fallDistance);
		}
	}

	@Inject(method = "postHit", at = @At("TAIL"))
	private void elementals$windBurst(ItemStack stack, LivingEntity target, LivingEntity attacker, CallbackInfo ci) {
		// The fall distance is only reset after postHit, so this still tells whether the hit was a smash.
		if (ElementalGear.WIND_MACE.is(stack) && MaceItem.shouldDealAdditionalDamage(attacker) && attacker instanceof ServerPlayerEntity player) {
			windBurst(player.getEntityWorld(), player);
		}
	}

	/** Same explosion as the vanilla Wind Burst enchantment: knocks the attacker back up into the air. */
	private static void windBurst(ServerWorld world, ServerPlayerEntity player) {
		Optional<RegistryEntryList<net.minecraft.block.Block>> immune = world.getRegistryManager().getOrThrow(RegistryKeys.BLOCK)
			.getOptional(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(list -> list);
		// No source entity: the explosion skips its source, and the whole point is to knock the attacker back up.
		world.createExplosion(
			null,
			null,
			new AdvancedExplosionBehavior(true, false, Optional.of(WIND_BURST_KNOCKBACK), immune),
			player.getX(),
			player.getY(),
			player.getZ(),
			WIND_BURST_RADIUS,
			false,
			World.ExplosionSourceType.TRIGGER,
			ParticleTypes.GUST_EMITTER_SMALL,
			ParticleTypes.GUST_EMITTER_LARGE,
			WeightedPool.empty(),
			SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST
		);
	}
}
