package com.kuzey.elementals.ability;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * Wind Mace highlight colors, worked out on the server where the target's exact health, absorption, armor,
 * protection and effects are known: what would a mace hit from the attacker's current fall do?
 * Red = one-hit kill, black = breaks all their armor, brown = both, green = only damages.
 */
public final class MaceHighlightColors {
	public static final int RED = 0xFF2020;
	public static final int GREEN = 0x30FF30;
	public static final int BLACK = 0x000000;
	public static final int BROWN = 0x8B4513;
	public static final double RANGE = 64.0;
	private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private MaceHighlightColors() {
	}

	public static int colorFor(ServerPlayerEntity attacker, PlayerEntity target, boolean bonus) {
		float raw = expectedDamage(attacker, target, bonus);
		boolean kills = damageTaken(target, raw, attacker.getDamageSources().playerAttack(attacker)) >= target.getHealth() + target.getAbsorptionAmount()
			&& !holdsTotem(target);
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

	/** Damage of a fully charged hit with the held weapon, including the mace smash, Density and the critical hit of a fall. */
	private static float expectedDamage(ServerPlayerEntity attacker, PlayerEntity target, boolean bonus) {
		DamageSource source = attacker.getDamageSources().playerAttack(attacker);
		float damage = (float) attacker.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
		damage += attacker.getMainHandStack().getItem().getBonusAttackDamage(target, damage, source);
		if (attacker.fallDistance > 0.0F && !attacker.isOnGround() && !attacker.isClimbing() && !attacker.isTouchingWater()) {
			damage *= 1.5F;
		}
		return bonus ? damage + 3.0F : damage;
	}

	/** What is left of a hit after the target's armor, protection enchantments and Resistance. */
	private static float damageTaken(PlayerEntity target, float damage, DamageSource source) {
		float left = DamageUtil.getDamageLeft(target, damage, source, (float) target.getArmor(), (float) target.getAttributeValue(EntityAttributes.GENERIC_ARMOR_TOUGHNESS));
		if (target.getWorld() instanceof ServerWorld world) {
			left = DamageUtil.getInflictedDamage(left, EnchantmentHelper.getProtectionAmount(world, target, source));
		}
		StatusEffectInstance resistance = target.getStatusEffect(StatusEffects.RESISTANCE);
		if (resistance != null) {
			left *= Math.max(0.0F, 1.0F - 0.2F * (resistance.getAmplifier() + 1));
		}
		return left;
	}

	private static boolean holdsTotem(PlayerEntity target) {
		return target.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING) || target.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
	}

	/** Each worn armor piece loses max(1, damage / 4) durability from a hit. */
	private static boolean breaksAllArmor(PlayerEntity target, float raw) {
		int perPiece = (int) Math.max(1.0F, raw / 4.0F);
		boolean anyArmor = false;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack stack = target.getEquippedStack(slot);
			if (stack.isEmpty()) {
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
