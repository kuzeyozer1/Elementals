package com.kuzey.elementals.item;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.component.type.TooltipDisplayComponent;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.world.World;
import net.minecraft.world.explosion.AdvancedExplosionBehavior;

/** A mace with built-in Density V and Wind Burst II. */
public class WindMaceItem extends MaceItem {
	/** Density V adds 0.5 damage per level for every block fallen. */
	public static final float DENSITY_PER_BLOCK = 2.5F;
	/** Knockback multiplier of vanilla Wind Burst II. */
	private static final float WIND_BURST_KNOCKBACK = 1.75F;
	private static final float WIND_BURST_RADIUS = 3.5F;

	public WindMaceItem(Settings settings) {
		super(settings);
	}

	@Override
	public float getBonusAttackDamage(Entity target, float baseAttackDamage, DamageSource damageSource) {
		float bonus = super.getBonusAttackDamage(target, baseAttackDamage, damageSource);
		if (bonus > 0.0F && damageSource.getSource() instanceof LivingEntity attacker) {
			bonus += DENSITY_PER_BLOCK * attacker.fallDistance;
		}
		return bonus;
	}

	@Override
	public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		boolean smash = shouldDealAdditionalDamage(attacker);
		super.postHit(stack, target, attacker);
		if (smash && attacker instanceof ServerPlayerEntity player) {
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

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
		tooltip.accept(Text.literal("Passive: Density V and Wind Burst II").formatted(Formatting.AQUA));
		tooltip.accept(Text.literal("/elementals ability weapon1: launch 25 blocks, no fall damage").formatted(Formatting.GRAY));
		tooltip.accept(Text.literal("/elementals ability weapon2: highlight players by hit outcome").formatted(Formatting.GRAY));
		tooltip.accept(Text.literal("/elementals ability weaponpotion: launch 30, highlight, +3 damage").formatted(Formatting.WHITE));
	}
}
