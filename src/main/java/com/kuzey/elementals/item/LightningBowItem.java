package com.kuzey.elementals.item;

import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.Unit;
import net.minecraft.world.World;

/** Needs no arrows and always shoots plain arrows that cannot be picked up. */
public class LightningBowItem extends BowItem {
	/** Base arrow damage of a Power V bow (2.0 + 3.0). The extra +2 is added on hit. */
	public static final double POWER_V_DAMAGE = 5.0;

	public LightningBowItem(Settings settings) {
		super(settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		user.setCurrentHand(hand);
		return TypedActionResult.consume(user.getStackInHand(hand));
	}

	@Override
	public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
		if (!(user instanceof PlayerEntity player)) {
			return;
		}
		float pull = getPullProgress(this.getMaxUseTime(stack, user) - remainingUseTicks);
		if (pull < 0.1F) {
			return;
		}
		if (world instanceof ServerWorld serverWorld) {
			ItemStack arrow = new ItemStack(Items.ARROW);
			arrow.set(DataComponentTypes.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
			this.shootAll(serverWorld, player, player.getActiveHand(), stack, List.of(arrow), pull * 3.0F, 1.0F, pull == 1.0F, null);
		}
		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.PLAYERS, 1.0F,
			1.0F / (world.getRandom().nextFloat() * 0.4F + 1.2F) + pull * 0.5F);
		player.incrementStat(Stats.USED.getOrCreateStat(this));
	}

	@Override
	protected ProjectileEntity createArrowEntity(World world, LivingEntity shooter, ItemStack weaponStack, ItemStack projectileStack, boolean critical) {
		ProjectileEntity projectile = super.createArrowEntity(world, shooter, weaponStack, projectileStack, critical);
		if (projectile instanceof PersistentProjectileEntity arrow) {
			arrow.setDamage(POWER_V_DAMAGE);
			arrow.pickupType = PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY;
		}
		return projectile;
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.literal("Passive: no arrows needed, Power V +2 damage").formatted(Formatting.YELLOW));
		tooltip.add(Text.literal("/elementals ability weapon1: +4 damage for 5 seconds").formatted(Formatting.GRAY));
		tooltip.add(Text.literal("/elementals ability weapon2: hits strike lightning for 10 seconds").formatted(Formatting.GRAY));
		tooltip.add(Text.literal("/elementals ability weaponpotion: both + 5 armor damage for 7s").formatted(Formatting.YELLOW));
	}
}
