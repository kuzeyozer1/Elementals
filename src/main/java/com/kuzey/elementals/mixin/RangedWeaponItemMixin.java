package com.kuzey.elementals.mixin;

import com.kuzey.elementals.item.ElementalGear;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lightning Bow arrows hit like a Power V bow's. */
@Mixin(RangedWeaponItem.class)
public abstract class RangedWeaponItemMixin {
	@Inject(method = "createArrowEntity", at = @At("RETURN"))
	private void elementals$powerFive(World world, LivingEntity shooter, ItemStack weaponStack, ItemStack projectileStack, boolean critical,
		CallbackInfoReturnable<ProjectileEntity> cir) {
		if (ElementalGear.LIGHTNING_BOW.is(weaponStack) && cir.getReturnValue() instanceof PersistentProjectileEntity arrow) {
			arrow.setDamage(ElementalGear.POWER_V_DAMAGE);
			arrow.pickupType = PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY;
		}
	}
}
