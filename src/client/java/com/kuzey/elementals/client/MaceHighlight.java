package com.kuzey.elementals.client;

import com.kuzey.elementals.item.ElementalGear;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;

/**
 * Wind Mace ability 2: outlines other players, visible only to you, by what a mace hit from your current fall would do.
 * Red = one-hit kill, black = breaks all their armor, brown = both, green = only damages.
 */
public final class MaceHighlight {
	public static final int RED = 0xFF2020;
	public static final int GREEN = 0x30FF30;
	public static final int BLACK = 0x000000;
	public static final int BROWN = 0x8B4513;
	private static final double RANGE = 64.0;
	private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private MaceHighlight() {
	}

	/** The outline color for an entity, or null if it should not be highlighted. */
	public static Integer colorFor(Entity entity) {
		if (!ClientState.maceHighlight && !ClientState.maceBonus) {
			return null;
		}
		ClientPlayerEntity self = MinecraftClient.getInstance().player;
		if (self == null || entity == self || !(entity instanceof PlayerEntity target) || target.isSpectator() || !target.isAlive()
			|| target.squaredDistanceTo(self) > RANGE * RANGE) {
			return null;
		}

		float raw = expectedRawDamage(self);
		float afterArmor = DamageUtil.getDamageLeft(target, raw, self.getDamageSources().playerAttack(self), (float) target.getArmor(),
			(float) target.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS));
		boolean kills = afterArmor >= target.getHealth() + target.getAbsorptionAmount();
		boolean breaks = breaksAllArmor(target, raw);
		if (kills && breaks) {
			return BROWN;
		} else if (kills) {
			return RED;
		} else if (breaks) {
			return BLACK;
		}
		return GREEN;
	}

	/** Mirrors the vanilla mace smash formula, plus built-in Density V and the potion ability's +3. */
	private static float expectedRawDamage(ClientPlayerEntity self) {
		float damage = (float) self.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
		float fall = (float) self.fallDistance;
		if (fall > 1.5F && !self.isGliding()) {
			float smash;
			if (fall <= 3.0F) {
				smash = 4.0F * fall;
			} else if (fall <= 8.0F) {
				smash = 12.0F + 2.0F * (fall - 3.0F);
			} else {
				smash = 22.0F + fall - 8.0F;
			}
			damage += smash + ElementalGear.DENSITY_PER_BLOCK * fall;
		}
		if (fall > 0.0F && !self.isOnGround() && !self.isClimbing() && !self.isTouchingWater()) {
			damage *= 1.5F;
		}
		if (ClientState.maceBonus) {
			damage += 3.0F;
		}
		return damage;
	}

	private static boolean breaksAllArmor(PlayerEntity target, float raw) {
		int perPiece = (int) Math.max(1.0F, raw / 4.0F);
		boolean anyArmor = false;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack stack = target.getEquippedStack(slot);
			if (stack.isEmpty() || !stack.contains(DataComponentTypes.EQUIPPABLE)) {
				continue;
			}
			anyArmor = true;
			if (!stack.isDamageable() || stack.getMaxDamage() - stack.getDamage() > perPiece) {
				return false;
			}
		}
		return anyArmor;
	}
}
